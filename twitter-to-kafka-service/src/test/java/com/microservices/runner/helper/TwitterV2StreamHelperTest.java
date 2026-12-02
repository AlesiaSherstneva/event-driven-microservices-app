package com.microservices.runner.helper;

import com.microservices.config.TwitterToKafkaConfigData;
import com.microservices.listener.TwitterKafkaStatusListener;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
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
}