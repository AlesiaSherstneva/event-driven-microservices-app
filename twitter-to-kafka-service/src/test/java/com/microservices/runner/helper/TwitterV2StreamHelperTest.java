package com.microservices.runner.helper;

import com.microservices.config.TwitterToKafkaConfigData;
import com.microservices.listener.TwitterKafkaStatusListener;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

@ExtendWith(MockitoExtension.class)
class TwitterV2StreamHelperTest {
    @Mock
    private TwitterToKafkaConfigData config;

    @Mock
    private TwitterKafkaStatusListener listener;

    private TwitterV2StreamHelper helper;

    @BeforeEach
    void setUp() {
        helper = new TwitterV2StreamHelper(config, listener);
    }

    @Test
    void formatSingleRuleSuccessfullyTest() {
        String testRule = "test rule", testTag = "test tag";
        Map<String, String> rules = Map.of(testRule, testTag);

        String formattedJson = helper.getFormattedStringForCreatingRules(rules);

        JSONArray partOfJson = new JSONObject(formattedJson).getJSONArray("add");

        assertAll(
                () -> assertThat(partOfJson).hasSize(1),
                () -> assertThat(partOfJson.getJSONObject(0).getString("value")).isEqualTo(testRule),
                () -> assertThat(partOfJson.getJSONObject(0).getString("tag")).isEqualTo(testTag)
        );
    }

    @Test
    void formatMultipleRulesSuccessfullyTest() {
        String testRule1 = "test rule 1", testRule2 = "test rule 2";
        String testTag1 = "test tag 1", testTag2 = "test tag 2";

        Map<String, String> rules = new LinkedHashMap<>();
        rules.put(testRule1, testTag1);
        rules.put(testRule2, testTag2);

        String formattedJson = helper.getFormattedStringForCreatingRules(rules);
        JSONArray partOfJson = new JSONObject(formattedJson).getJSONArray("add");

        assertAll(
                () -> assertThat(partOfJson).hasSize(2),
                () -> assertThat(partOfJson.getJSONObject(0).getString("value")).isEqualTo(testRule1),
                () -> assertThat(partOfJson.getJSONObject(0).getString("tag")).isEqualTo(testTag1),
                () -> assertThat(partOfJson.getJSONObject(1).getString("value")).isEqualTo(testRule2),
                () -> assertThat(partOfJson.getJSONObject(1).getString("tag")).isEqualTo(testTag2)
        );
    }

    @Test
    void formatEmptyRuleMapTest() {
        String formattedJson = helper.getFormattedStringForCreatingRules(Map.of());

        assertThat(new JSONObject(formattedJson).getJSONArray("add")).isEmpty();
    }

    @Test
    void formatSingleIdForDeletionSuccessfullyTest() {
        String id = "123";

        String formattedJson = helper.formatStringForDeletingRules(List.of(id));

        JSONArray ids = new JSONObject(formattedJson).getJSONObject("delete").getJSONArray("ids");

        assertThat(ids.toList()).containsExactly(id);
    }

    @Test
    void formatMultipleIdsForDeletionSuccessfullyTest() {
        List<String> idsList = List.of("1", "2", "3");

        String formattedJson = helper.formatStringForDeletingRules(idsList);

        JSONArray ids = new JSONObject(formattedJson).getJSONObject("delete").getJSONArray("ids");

        assertThat(ids.toList()).containsExactlyElementsOf(idsList);
    }

    @Test
    void formatTweetSuccessfullyTest() {
        Long tweetId = 123456789L, authorId = 135L;
        String text = "Test tweet";
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("UTC"));
        String createdAt = now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);

        String data = new JSONObject()
                .put("data", new JSONObject()
                        .put("created_at", createdAt)
                        .put("id", tweetId)
                        .put("text", text)
                        .put("author_id", authorId)
                ).toString();

        String formattedTweet = helper.getFormattedTweet(data);

        JSONObject json = new JSONObject(formattedTweet);

        assertAll(
                () -> assertThat(json.getLong("id")).isEqualTo(tweetId),
                () -> assertThat(json.getString("text")).isEqualTo(text),
                () -> assertThat(json.getJSONObject("user").getLong("id")).isEqualTo(authorId),
                () -> assertThat(json.getString("created_at")).isEqualTo(
                        now.format(DateTimeFormatter.ofPattern("EEE MMM dd HH:mm:ss zzz yyyy", Locale.ENGLISH))
                )
        );
    }

    @Test
    void formatTweetWhenJsonIsNotValidTest() {
        String data = "not a valid json";

        assertThatThrownBy(() -> helper.getFormattedTweet(data))
                .isInstanceOf(JSONException.class);
    }

    @Test
    void formatTweetWhenDataFieldIsMissingTest() {
        String data = new JSONObject().toString();

        assertThatThrownBy(() -> helper.getFormattedTweet(data))
                .isInstanceOf(JSONException.class)
                .hasMessageContaining("data")
                .hasMessageContaining("not found");
    }

    @Test
    void formatTweetWhenDataObjectIsNotValidTest() {
        String data = new JSONObject()
                .put("data", "not valid data field")
                .toString();

        assertThatThrownBy(() -> helper.getFormattedTweet(data))
                .isInstanceOf(ClassCastException.class);
    }

    @Test
    void formatTweetWhenRequiredFieldInDataIsMissingTest() {
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("UTC"));
        String createdAt = now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);

        String data = new JSONObject()
                .put("data", new JSONObject()
                        .put("created_at", createdAt)
                        .put("id", 10L)
                        .put("text", "Test tweet")
                ).toString();

        assertThatThrownBy(() -> helper.getFormattedTweet(data))
                .isInstanceOf(JSONException.class)
                .hasMessageContaining("author_id")
                .hasMessageContaining("not found");
    }

    @Test
    void formatTweetWhenCreatedAtFieldIsNotAValidDateTest() {
        String data = new JSONObject()
                .put("data", new JSONObject()
                        .put("created_at", "not a valid date")
                        .put("id", 1234L)
                        .put("text", "Test tweet")
                        .put("author_id", 567L)
                ).toString();

        assertThatThrownBy(() -> helper.getFormattedTweet(data))
                .isInstanceOf(DateTimeParseException.class);
    }
}