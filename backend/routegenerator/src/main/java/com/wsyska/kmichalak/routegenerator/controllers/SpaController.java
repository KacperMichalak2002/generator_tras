package com.wsyska.kmichalak.routegenerator.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {

    @GetMapping({"/", "/profil", "/trasy", "/logowanie", "/rejestracja"})
    public String index() {
        return "forward:/index.html";
    }
}
