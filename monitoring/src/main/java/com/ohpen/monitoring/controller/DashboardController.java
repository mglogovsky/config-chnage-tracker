package com.ohpen.monitoring.controller;

import com.ohpen.monitoring.repository.NotificationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final NotificationRepository repository;

    public DashboardController(NotificationRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("notifications", repository.findAllByOrderByReceivedAtDesc());
        model.addAttribute("totalCount", repository.count());
        return "dashboard";
    }
}
