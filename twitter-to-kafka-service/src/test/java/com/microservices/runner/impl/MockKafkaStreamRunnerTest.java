package com.microservices.runner.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MockKafkaStreamRunnerTest extends MockKafkaStreamRunnerBaseTest {
    @ParameterizedTest(name = "minTweetLength={0}, maxTweetLength={1}")
    @CsvSource({"1,  1", "1,  10", "0,  5", "3,  3", "5,  15", "10, 11"})
    void gerRandomTweetContentSuccessfullyTest(int minTweetLength, int maxTweetLength) {
        String[] keywords = {"java", "kafka"};

        for (int i = 0; i < 10; i++) {
            String content = runner.gerRandomTweetContent(keywords, minTweetLength, maxTweetLength);
            String[] words = content.split(" ");

            assertThat(content).containsAnyOf(keywords);
            assertThat(words.length).isBetween(minTweetLength, maxTweetLength + 1);
        }
    }

    @Test
    void gerRandomTweetContentWhenMinGreaterThanMaxTest() {
        assertThatThrownBy(() -> runner.gerRandomTweetContent(new String[]{"java"}, 10, 5))
                .isInstanceOf(IllegalArgumentException.class);
    }
}