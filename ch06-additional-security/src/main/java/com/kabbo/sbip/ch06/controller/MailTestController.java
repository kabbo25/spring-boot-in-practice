package com.kabbo.sbip.ch06.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class MailTestController {

    private final JavaMailSenderImpl javaMailSender;
    @GetMapping("/mail-test")
    public String page() {
        return "mail-test";
    }

    @PostMapping("/mail-test")
    public String test(Model model) {
        try{
           javaMailSender.testConnection();
           model.addAttribute("status","success");
        } catch (Exception e) {
            model.addAttribute("status","error");
            model.addAttribute("message",e.getMessage());
        }
        return "mail-test";
    }
}
