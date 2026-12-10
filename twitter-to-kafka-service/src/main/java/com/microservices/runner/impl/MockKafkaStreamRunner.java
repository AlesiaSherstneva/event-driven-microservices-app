package com.microservices.runner.impl;

import com.microservices.config.TwitterToKafkaConfigData;
import com.microservices.listener.TwitterKafkaStatusListener;
import com.microservices.runner.StreamRunner;
import com.microservices.util.Sleeper;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import twitter4j.Status;
import twitter4j.TwitterException;
import twitter4j.TwitterObjectFactory;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
@RequiredArgsConstructor
public class MockKafkaStreamRunner implements StreamRunner {
    private final TwitterToKafkaConfigData config;
    private final TwitterKafkaStatusListener listener;
    private final ExecutorService executor;
    private final Sleeper sleeper;

    private final AtomicBoolean running = new AtomicBoolean(false);

    private static final Logger LOGGER = LoggerFactory.getLogger(MockKafkaStreamRunner.class);
    private static final Random RANDOM = new Random();
    private static final String[] WORDS = new String[]{
            "Lorem", "ipsum", "dolor", "sit", "amet", "consectetuer", "adipiscing", "elit",
            "Maecenas", "porttitor", "conque", "massa", "Fusce", "posuere", "magna", "sed",
            "pulvinar", "ultricies", "purus", "lectus", "malesuada", "libero"
    };
    private static final String TWEET_AS_RAW_JSON = """
            {
                "created_at": "{0}",
                "id": {1},
                "text": "{2}",
                "user": {
                    "id": {3}
                }
            }
            """;
    private static final String TWITTER_STATUS_DATE_FORMAT = "EEE MMM dd HH:mm:ss zzz yyyy";

    @Override
    public void start() {
        String[] keywords = config.getTwitterKeywords().toArray(new String[0]);
        int minTweetLength = config.getMockMinTweetLength();
        int maxTweetLength = config.getMockMaxTweetLength();
        long sleepTimeMs = config.getMockSleepMs();

        LOGGER.info("Starting mock filtering twitter streams for keywords: {}", Arrays.toString(keywords));

        running.set(true);
        executor.submit(() -> simulateTwitterStream(keywords, minTweetLength, maxTweetLength, sleepTimeMs));
    }

    @PreDestroy
    public void stop() {
        running.set(false);
    }

    private void simulateTwitterStream(String[] keywords, int minTweetLength, int maxTweetLength, long sleepTimeMs) {
        while (running.get()) {
            try {
                String formattedTweetAsRawJson = getFormattedTweet(keywords, minTweetLength, maxTweetLength);
                Status status = TwitterObjectFactory.createStatus(formattedTweetAsRawJson);
                listener.onStatus(status);
                sleeper.sleep(sleepTimeMs);
            } catch (TwitterException ex) {
                LOGGER.error("Error creating twitter status!", ex);
                running.set(false);
            } catch (InterruptedException ex) {
                LOGGER.warn("Mock stream interrupted, stopping");
                Thread.currentThread().interrupt();
                running.set(false);
            }
        }
    }

    String getFormattedTweet(String[] keywords, int minTweetLength, int maxTweetLength) {
        String[] params = new String[]{
                ZonedDateTime.now().format(DateTimeFormatter.ofPattern(TWITTER_STATUS_DATE_FORMAT, Locale.ENGLISH)),
                String.valueOf(ThreadLocalRandom.current().nextLong(Long.MAX_VALUE)),
                gerRandomTweetContent(keywords, minTweetLength, maxTweetLength),
                String.valueOf(ThreadLocalRandom.current().nextLong(Long.MAX_VALUE))
        };

        String tweet = TWEET_AS_RAW_JSON;

        for (int i = 0; i < params.length; i++) {
            tweet = tweet.replace("{" + i + "}", params[i]);
        }

        return tweet;
    }

    String gerRandomTweetContent(String[] keywords, int minTweetLength, int maxTweetLength) {
        StringBuilder tweet = new StringBuilder();
        int tweetLength = RANDOM.nextInt(maxTweetLength - minTweetLength + 1) + minTweetLength;

        if (tweetLength == 0) {
            tweet.append(keywords[RANDOM.nextInt(keywords.length)]).append(" ");
        } else {
            for (int i = 0; i < tweetLength; i++) {
                tweet.append(WORDS[RANDOM.nextInt(WORDS.length)]).append(" ");
                if (i == tweetLength / 2) {
                    tweet.append(keywords[RANDOM.nextInt(keywords.length)]).append(" ");
                }
            }
        }

        return tweet.toString().trim();
    }
}