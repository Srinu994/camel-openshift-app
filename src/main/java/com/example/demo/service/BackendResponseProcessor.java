
package com.example.demo.service;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.camel.Exchange;
import org.springframework.stereotype.Component;

@Component
public class BackendResponseProcessor {

    public void failure(Exchange exchange, String service) {

        Map<String, Object> result =
            new LinkedHashMap<>();

        result.put("service", service);
        result.put("success", false);
        result.put("error", "Backend service unavailable");

        exchange.getMessage().setBody(result);
    }
}
