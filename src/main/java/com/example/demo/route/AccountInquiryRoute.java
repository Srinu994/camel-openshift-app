package com.example.demo.route;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

import com.example.demo.processor.AccountInquiryAggregationStrategy;
import com.example.demo.service.BackendResponseProcessor;

import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;

import org.springframework.stereotype.Component;

@Component
public class AccountInquiryRoute extends RouteBuilder {

    private final AccountInquiryAggregationStrategy aggregationStrategy;
    private final BackendResponseProcessor responseProcessor;

    public AccountInquiryRoute(
            AccountInquiryAggregationStrategy aggregationStrategy,
            BackendResponseProcessor responseProcessor) {

        this.aggregationStrategy = aggregationStrategy;
        this.responseProcessor = responseProcessor;
    }

    @Override
    public void configure() {

        restConfiguration()
            .component("platform-http")
            .port(8080);

        // REST API
        rest("/account-inquiry")
            .get("/{id}")
            .to("direct:accountInquiry");

        // Main orchestration
        from("direct:accountInquiry")

            .multicast(aggregationStrategy)
                .parallelProcessing()
                .to(
                    "direct:customerBackend",
                    "direct:accountBackend"
                )
            .end()

            // Validate both backend responses
            .process(exchange -> {

                Map<String, Object> results =
                    exchange.getMessage().getBody(Map.class);

                Map<String, Object> customer =
                    (Map<String, Object>) results.get("customer");

                Map<String, Object> account =
                    (Map<String, Object>) results.get("account");

                List<String> failures = new ArrayList<>();

                if (customer == null ||
                    !Boolean.TRUE.equals(customer.get("success"))) {

                    failures.add("CUSTOMER_SERVICE");
                }

                if (account == null ||
                    !Boolean.TRUE.equals(account.get("success"))) {

                    failures.add("ACCOUNT_SERVICE");
                }

                if (!failures.isEmpty()) {

                    exchange.getMessage().setHeader(
                        Exchange.HTTP_RESPONSE_CODE, 502);

                    Map<String, Object> error =
                        new LinkedHashMap<>();

                    error.put("error", "BACKEND_SERVICE_FAILURE");
                    error.put("failedServices", failures);

                    exchange.getMessage().setBody(error);

                } else {

                    Map<String, Object> response =
                        new LinkedHashMap<>();

                    response.put("customer", customer.get("data"));
                    response.put("account", account.get("data"));

                    exchange.getMessage().setHeader(
                        Exchange.HTTP_RESPONSE_CODE, 200);

                    exchange.getMessage().setBody(response);
                }

                exchange.getMessage().setHeader(
                    Exchange.CONTENT_TYPE, "application/json");
            })

            // Convert final Java Map into JSON
            .marshal().json(JsonLibrary.Jackson);


        // Customer Backend
        from("direct:customerBackend")

            .doTry()

                .toD("http://localhost:8080/mock/customer/${header.id}?bridgeEndpoint=true")

                // JSON String to Java Map
                .unmarshal().json(JsonLibrary.Jackson, Map.class)

                .process(exchange -> {

                    Map<String, Object> data =
                        exchange.getMessage().getBody(Map.class);

                    Map<String, Object> result =
                        new LinkedHashMap<>();

                    result.put("service", "customer");
                    result.put("success", true);
                    result.put("data", data);

                    exchange.getMessage().setBody(result);
                })

            .doCatch(Exception.class)

                .process(exchange ->
                    responseProcessor.failure(exchange, "customer"))

            .end();


        // Account Backend
        from("direct:accountBackend")

            .doTry()

                .toD("http://localhost:8080/mock/account/${header.id}?bridgeEndpoint=true")

                // JSON String to Java Map
                .unmarshal().json(JsonLibrary.Jackson, Map.class)

                .process(exchange -> {

                    Map<String, Object> data =
                        exchange.getMessage().getBody(Map.class);

                    Map<String, Object> result =
                        new LinkedHashMap<>();

                    result.put("service", "account");
                    result.put("success", true);
                    result.put("data", data);

                    exchange.getMessage().setBody(result);
                })

            .doCatch(Exception.class)

                .process(exchange ->
                    responseProcessor.failure(exchange, "account"))

            .end();

    }
}
