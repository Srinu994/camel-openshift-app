
package com.example.demo.processor;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.camel.AggregationStrategy;
import org.apache.camel.Exchange;

import org.springframework.stereotype.Component;

@Component
public class AccountInquiryAggregationStrategy
        implements AggregationStrategy {

    @Override
    public Exchange aggregate(
            Exchange oldExchange,
            Exchange newExchange) {

        Map<String, Object> result;

        if (oldExchange == null) {

            result = new LinkedHashMap<>();

        } else {

            result = oldExchange.getMessage()
                    .getBody(Map.class);
        }

        Map<String, Object> backendResponse =
            newExchange.getMessage().getBody(Map.class);

        String service =
            (String) backendResponse.get("service");

        result.put(service, backendResponse);

        if (oldExchange == null) {

            newExchange.getMessage().setBody(result);

            return newExchange;
        }

        oldExchange.getMessage().setBody(result);

        return oldExchange;
    }
}
