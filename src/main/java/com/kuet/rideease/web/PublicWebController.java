package com.kuet.rideease.web;

import com.kuet.rideease.dto.DriverRegistrationRequest;
import com.kuet.rideease.dto.PassengerRegistrationRequest;
import com.kuet.rideease.entity.VehicleType;
import com.kuet.rideease.service.DriverService;
import com.kuet.rideease.service.PlaceService;
import com.kuet.rideease.service.PricingService;
import com.kuet.rideease.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class PublicWebController implements ErrorController {

    private final UserService userService;
    private final DriverService driverService;
    private final PlaceService placeService;
    private final PricingService pricingService;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("places", placeService.getActivePlaces());
        model.addAttribute("pricing", pricingService.getPricingSettings());
        return "home";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPassengerPage(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new PassengerRegistrationRequest());
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String registerPassengerSubmit(
            @Valid @ModelAttribute("form") PassengerRegistrationRequest form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        try {
            userService.registerPassenger(form);
            redirectAttributes.addFlashAttribute("successMessage", "Your passenger account is ready! Please sign in below.");
            return "redirect:/login?portal=passenger";
        } catch (RuntimeException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/register/driver")
    public String registerDriverPage(Model model) {
        if (!model.containsAttribute("form")) {
            DriverRegistrationRequest req = new DriverRegistrationRequest();
            req.setSeatCount(4);
            req.setVehicleType(VehicleType.CAR);
            model.addAttribute("form", req);
        }
        model.addAttribute("vehicleTypes", VehicleType.values());
        return "auth/register-driver";
    }

    @PostMapping("/register/driver")
    public String registerDriverSubmit(
            @Valid @ModelAttribute("form") DriverRegistrationRequest form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("vehicleTypes", VehicleType.values());
            return "auth/register-driver";
        }
        try {
            driverService.registerDriver(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Application submitted! Sign in below anytime to check your review status.");
            return "redirect:/login?portal=driver";
        } catch (RuntimeException ex) {
            model.addAttribute("vehicleTypes", VehicleType.values());
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register-driver";
        }
    }

    @RequestMapping("/access-denied")
    public String accessDenied(HttpServletResponse response, Model model) {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        model.addAttribute("pageTitle", "Access Restricted");
        model.addAttribute("friendlyHeading", "You don't have access to this page");
        model.addAttribute("friendlyMessage", "Please return to your home screen or sign in with the right account.");
        return "error/friendly-error";
    }

    @RequestMapping("/error")
    public String handleError(HttpServletRequest request, Model model) {
        Object statusAttr = request.getAttribute("jakarta.servlet.error.status_code");
        int code = statusAttr instanceof Integer i ? i : 500;
        if (code == 403) {
            model.addAttribute("pageTitle", "Access Restricted");
            model.addAttribute("friendlyHeading", "You don't have access to this page");
            model.addAttribute("friendlyMessage", "Please return to your home screen.");
        } else if (code == 404) {
            model.addAttribute("pageTitle", "Page Not Found");
            model.addAttribute("friendlyHeading", "We couldn't find that page");
            model.addAttribute("friendlyMessage", "The page you are looking for may have moved.");
        } else {
            model.addAttribute("pageTitle", "Notice");
            model.addAttribute("friendlyHeading", "Something went wrong, please try again");
            model.addAttribute("friendlyMessage", "We ran into an unexpected problem. Please go back and try again.");
        }
        return "error/friendly-error";
    }
}
