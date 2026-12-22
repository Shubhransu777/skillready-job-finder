package com.jobfinder.notification;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping("/alerts/unsubscribe")
    public String unsubscribe(@RequestParam String token, Model model) {
        boolean ok = alertService.unsubscribeByToken(token);
        model.addAttribute("success", ok);
        return "alerts/unsubscribe";
    }
}
