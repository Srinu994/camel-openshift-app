
package com.example.demo.route;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class MockBackendRoute extends RouteBuilder {

    @Override
    public void configure() {

        // Customer Backend
        from("platform-http:/mock/customer/{id}?httpMethodRestrict=GET")

            .setHeader("Content-Type",
                constant("application/json"))

            .setBody(simple(
                "{\"customerId\":\"${header.id}\","
              + "\"customerName\":\"Srinu\","
              + "\"email\":\"srinu@gmail.com\"}"
            ));


        // Account Backend
        from("platform-http:/mock/account/{id}?httpMethodRestrict=GET")

            .setHeader("Content-Type",
                constant("application/json"))

            .setBody(simple(
                "{\"accountNumber\":\"1234567890\","
              + "\"accountType\":\"Savings\","
              + "\"balance\":50000,"
              + "\"currency\":\"INR\"}"
            ));
    }
}
