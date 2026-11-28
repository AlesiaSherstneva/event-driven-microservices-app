package com.microservices.runner.impl;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

class MockKafkaStreamRunnerTest extends MockKafkaStreamRunnerBaseTest {
    @Test
    void getFormattedTweetSuccessfullyTest() {
        String key = "java";

        String tweet = runner.getFormattedTweet(new String[]{key}, 3, 5);

        JSONObject json = new JSONObject(tweet);

        assertAll(
                () -> assertThat(json.getLong("id")).isPositive(),
                () -> assertThat(json.getString("created_at")).isNotEmpty(),
                () -> assertThat(json.getString("text")).isNotEmpty().contains(key),
                () -> assertThat(json.getJSONObject("user").getLong("id")).isPositive()
        );
    }

    @Test
    void getFormattedTweetWhenKeywordsIsNullTest() {
        assertThatThrownBy(() -> runner.getFormattedTweet(null, 1, 3))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void getFormattedTweetWhenKeywordsArrayIsEmptyTest() {
        assertThatThrownBy(() -> runner.getFormattedTweet(new String[0], 1, 3))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getFormattedTweetWhenMinGreaterThanMaxTest() {
        assertThatThrownBy(() -> runner.getFormattedTweet(new String[]{"java"}, 10, 5))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "minTweetLength={0}, maxTweetLength={1}")
    @CsvSource({"1,  1", "1,  10", "0,  5", "3,  3", "5,  15", "10, 11"})
    void gerRandomTweetContentSuccessfullyTest(int minTweetLength, int maxTweetLength) {
        String[] keywords = {"java", "kafka"};

        String content = runner.gerRandomTweetContent(keywords, minTweetLength, maxTweetLength);
        String[] words = content.split(" ");

        assertAll(
                () -> assertThat(content).containsAnyOf(keywords),
                () -> assertThat(words.length).isBetween(minTweetLength, maxTweetLength + 1)
        );
    }

    @Test
    void gerRandomTweetContentWhenContentLengthEqualsZeroTest() {
        String[] keywords = {"java", "kafka"};

        String content = runner.gerRandomTweetContent(keywords, 0, 0);

        assertAll(
                () -> assertThat(content).containsAnyOf(keywords),
                () -> assertThat(content.split(" ")).hasSize(1)
        );
    }
}