package com.hamitk.legalmatchplatform.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller // RestController DEĞİL, normal Controller olmalı (HTML döneceği için)
public class WebController {

    @GetMapping("/login")
    public String loginPage() {
        return "login"; // resources/templates/login.html dosyasını ekrana basar
    }

    @GetMapping("/dashboard")
    public String dashboardPage() {
        return "dashboard"; // Giriş yaptıktan sonra yönlendirilecek ana panel
    }
}