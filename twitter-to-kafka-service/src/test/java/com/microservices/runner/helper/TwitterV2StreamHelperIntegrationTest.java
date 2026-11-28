package com.microservices.runner.helper;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.microservices.config.TwitterToKafkaConfigData;
import com.microservices.listener.TwitterKafkaStatusListener;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import twitter4j.Status;
import twitter4j.TwitterException;
import twitter4j.TwitterObjectFactory;

import java.io.IOException;
import java.net.URISyntaxException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
public class TwitterV2StreamHelperIntegrationTest {
    @Mock
    private TwitterToKafkaConfigData config;

    @Mock
    private TwitterKafkaStatusListener listener;

    private TwitterV2StreamHelper helper;

    private static WireMockServer wireMock;

    private static final String RULES_URI = "/2/tweets/search/stream/rules";
    private static final String STREAM_URI = "/2/tweets/search/stream";
    private static final String BEARER_TOKEN = "my-secret-test-generated-token";

    @BeforeAll
    static void beforeAll() {
        wireMock = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMock.start();
    }

    @BeforeEach
    void setUp() {
        wireMock.resetAll();

        lenient().when(config.getTwitterV2RulesBaseUrl())
                .thenReturn(String.format("%s%s", wireMock.baseUrl(), RULES_URI));
        lenient().when(config.getTwitterV2BaseUrl())
                .thenReturn(String.format("%s%s", wireMock.baseUrl(), STREAM_URI));

        helper = new TwitterV2StreamHelper(config, listener);
    }

    @Test
    void deleteExistingAndCreateNewRulesTest() throws IOException, URISyntaxException {
        String oldRule = "test old rule", oldTag = "test old tag";
        String newRule = "test new rule", newTag = "test new tag";

        wireMock.stubFor(get(urlEqualTo(RULES_URI))
                .willReturn(okJson(createRules(oldRule, oldTag))));

        wireMock.stubFor(post(urlEqualTo(RULES_URI))
                .inScenario("rules")
                .whenScenarioStateIs(STARTED)
                .withRequestBody(matchingJsonPath("$.delete.ids[0]", equalTo(oldRule)))
                .willReturn(okJson("{}"))
                .willSetStateTo("deleted"));

        wireMock.stubFor(post(urlEqualTo(RULES_URI))
                .inScenario("rules")
                .whenScenarioStateIs("deleted")
                .withRequestBody(matchingJsonPath("$.add[0].value", equalTo(newRule)))
                .withRequestBody(matchingJsonPath("$.add[0].tag", equalTo(newTag)))
                .willReturn(okJson("{}")));

        helper.setupRules(BEARER_TOKEN, Map.of(newRule, newTag));

        wireMock.verify(1, getRequestedFor(urlEqualTo(RULES_URI))
                .withHeader("Authorization", equalTo("Bearer %s".formatted(BEARER_TOKEN))));
        wireMock.verify(1, postRequestedFor(urlEqualTo(RULES_URI))
                .withRequestBody(matchingJsonPath("$.delete.ids[0]", equalTo(oldRule))));
        wireMock.verify(1, postRequestedFor(urlEqualTo(RULES_URI))
                .withRequestBody(matchingJsonPath("$.add[0].value", equalTo(newRule))));
    }

    private String createRules(String ruleId, String ruleValue) {
        JSONObject data = new JSONObject()
                .put("id", ruleId)
                .put("value", ruleValue);

        String createdAt = formatStringTimeFromCurrent();
        JSONObject meta = new JSONObject()
                .put("sent", createdAt)
                .put("result_count", data.length());

        return new JSONObject()
                .put("data", new JSONArray().put(data))
                .put("meta", meta)
                .toString();
    }

    @Test
    void createNewRulesWhenThereAreNoExistingRulesTest() throws IOException, URISyntaxException {
        String newRule = "test rule", newTag = "test tag";

        wireMock.stubFor(get(urlEqualTo(RULES_URI))
                .willReturn(okJson("{}")));

        wireMock.stubFor(post(urlEqualTo(RULES_URI))
                .withRequestBody(matchingJsonPath("$.add"))
                .willReturn(okJson("{}")));

        helper.setupRules(BEARER_TOKEN, Map.of(newRule, newTag));

        wireMock.verify(1, getRequestedFor(urlEqualTo(RULES_URI)));
        wireMock.verify(0, postRequestedFor(urlEqualTo(RULES_URI))
                .withRequestBody(matchingJsonPath("$.delete")));
        wireMock.verify(1, postRequestedFor(urlEqualTo(RULES_URI))
                .withRequestBody(matchingJsonPath("$.add[0].value", equalTo(newRule))));
    }

    @Test
    void connectStreamAndDispatchAllTweetsToListenerTest() throws Exception {
        String tweet1 = formatTweet("1", "42", "First test tweet");
        String tweet2 = formatTweet("2", "43", "Second test tweet");

        wireMock.stubFor(get(urlEqualTo(STREAM_URI))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(String.format("%s\n%s\n", tweet1, tweet2))));

        helper.connectStream(BEARER_TOKEN);

        verify(listener, times(2)).onStatus(any(Status.class));
    }

    @Test
    void connectStreamWhenCreateStatusFailsTest() throws Exception {
        String tweet = formatTweet("1", "321", "Bad tweet");

        wireMock.stubFor(get(urlEqualTo(STREAM_URI))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody(String.format("%s\n", tweet))));

        try (MockedStatic<TwitterObjectFactory> factoryMock = mockStatic(TwitterObjectFactory.class)) {
            factoryMock.when(() -> TwitterObjectFactory.createStatus(anyString()))
                    .thenThrow(new TwitterException("bad status"));

            helper.connectStream(BEARER_TOKEN);

            verify(listener, never()).onStatus(any(Status.class));
            factoryMock.verify(() -> TwitterObjectFactory.createStatus(anyString()), times(1));
        }
    }

    private static String formatTweet(String tweetId, String authorId, String text) {
        String createdAt = formatStringTimeFromCurrent();

        JSONObject data = new JSONObject()
                .put("created_at", createdAt)
                .put("id", tweetId)
                .put("text", text)
                .put("author_id", authorId);

        return new JSONObject().put("data", data).toString();
    }

    private static String formatStringTimeFromCurrent() {
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("UTC"));

        return now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    @Test
    void connectStreamAndCheckBearerTokenTest() throws IOException, URISyntaxException {
        wireMock.stubFor(get(urlEqualTo(STREAM_URI))
                .willReturn(aResponse().withStatus(200).withBody("")));

        helper.connectStream(BEARER_TOKEN);

        wireMock.verify(getRequestedFor(urlEqualTo(STREAM_URI))
                .withHeader("Authorization", equalTo("Bearer %s".formatted(BEARER_TOKEN))));
    }

    @AfterEach
    void tearDown() {
        verifyNoMoreInteractions(listener);
    }

    @AfterAll
    static void afterAll() {
        wireMock.stop();
    }
}