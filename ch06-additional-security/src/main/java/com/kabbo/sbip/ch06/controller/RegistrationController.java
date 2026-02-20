package com.kabbo.sbip.ch06.controller;

import com.kabbo.sbip.ch06.dto.UserDto;
import com.kabbo.sbip.ch06.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class RegistrationController {

    public final UserService userService;

    @GetMapping("/add-user")
    public String register(Model model) {
        model.addAttribute("user", new UserDto("", "", "", ""));
        return "add-user";
    }

    @PostMapping("add-user")
    public String register(@Valid @ModelAttribute("user") UserDto userDto,
                           BindingResult result,Model model) {

        if (result.hasErrors()) {
            model.addAttribute("errorMessage", "please insert the form data properly");
            return "add-user";
        }
        if(!userService.createUser(userDto).isSuccess()){
            model.addAttribute("errorMessage","Data already exist")    ;
            return "add-user";
        }
        return "redirect:add-user?success";
    }
}
