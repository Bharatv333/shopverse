package com.shopverse.product;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RefreshScope       // on refresh, throw this bean away; the next request builds a new one with the new @Value
@RestController
public class AnnouncementController {
    @Value("${shop.announcement:}")
    private String announcement;

    @GetMapping("/announcement")
    public String announcement(){
        return announcement;
    }
}
