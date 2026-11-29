package com.kuet.rideease.web;

import com.kuet.rideease.dto.DriverDto;
import com.kuet.rideease.dto.RideDto;
import com.kuet.rideease.dto.UserDto;
import com.kuet.rideease.entity.ApprovalStatus;
import com.kuet.rideease.entity.RideStatus;
import com.kuet.rideease.entity.User;
import com.kuet.rideease.service.AuthHelperService;
import com.kuet.rideease.service.DriverService;
import com.kuet.rideease.service.RideService;
import com.kuet.rideease.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/driver")
@RequiredArgsConstructor
public class DriverWebController {

    private final AuthHelperService authHelperService;
    private final DriverService driverService;
    private final UserService userService;
    private final RideService rideService;

    @GetMapping("/pending")
    public String pendingPage(Model model) {
        User current = authHelperService.getCurrentUser();
        DriverDto driver = driverService.getDriverByUserId(current.getId());
        if (driver.getApprovalStatus() == ApprovalStatus.APPROVED) {
            return "redirect:/driver/home";
        }
        model.addAttribute("driver", driver);
        return "driver/pending";
    }

    @GetMapping("/home")
    public String home(Model model) {
        User current = authHelperService.getCurrentUser();
        DriverDto driver = driverService.getDriverByUserId(current.getId());
        model.addAttribute("driver", driver);
        model.addAttribute("activeRide", rideService.getCurrentActiveRideForDriver().orElse(null));
        model.addAttribute("earnings", driverService.getDriverEarnings(driver.getId()));
        return "driver/home";
    }

    @PostMapping("/availability")
    public String toggleAvailability(@RequestParam boolean online, RedirectAttributes redirectAttributes) {
        User current = authHelperService.getCurrentUser();
        DriverDto driver = driverService.getDriverByUserId(current.getId());
        driverService.updateAvailability(driver.getId(), online);
        redirectAttributes.addFlashAttribute("successMessage",
                online ? "You are now online and ready for trips." : "You are now offline.");
        return "redirect:/driver/home";
    }

    @GetMapping("/requests")
    public String requests(Model model) {
        User current = authHelperService.getCurrentUser();
        DriverDto driver = driverService.getDriverByUserId(current.getId());
        model.addAttribute("driver", driver);
        model.addAttribute("activeRide", rideService.getCurrentActiveRideForDriver().orElse(null));
        model.addAttribute("requests", rideService.getIncomingRideRequestsForDriver());
        return "driver/requests";
    }

    @PostMapping("/requests/{id}/accept")
    public String acceptRide(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            rideService.updateRideStatus(id, RideDto.StatusUpdateRequest.builder()
                    .status(RideStatus.ACCEPTED)
                    .build());
            redirectAttributes.addFlashAttribute("successMessage", "You accepted the trip! Head to the pickup point.");
            return "redirect:/driver/trip/" + id;
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/driver/requests";
        }
    }

    @PostMapping("/requests/{id}/decline")
    public String declineRide(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            rideService.rejectRide(id);
            redirectAttributes.addFlashAttribute("successMessage", "Trip request declined.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/driver/requests";
    }

    @GetMapping("/trip/{id}")
    public String tripView(@PathVariable Long id, Model model) {
        model.addAttribute("ride", rideService.getRideById(id));
        return "driver/trip";
    }

    @PostMapping("/trip/{id}/start")
    public String startTrip(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            rideService.updateRideStatus(id, RideDto.StatusUpdateRequest.builder()
                    .status(RideStatus.IN_TRANSIT)
                    .build());
            redirectAttributes.addFlashAttribute("successMessage", "Trip started! Drive safely.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/driver/trip/" + id;
    }

    @PostMapping("/trip/{id}/complete")
    public String completeTrip(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            rideService.updateRideStatus(id, RideDto.StatusUpdateRequest.builder()
                    .status(RideStatus.COMPLETED)
                    .build());
            redirectAttributes.addFlashAttribute("successMessage", "Trip completed! Great job.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/driver/trip/" + id;
    }

    @GetMapping("/earnings")
    public String earnings(Model model) {
        User current = authHelperService.getCurrentUser();
        DriverDto driver = driverService.getDriverByUserId(current.getId());
        model.addAttribute("driver", driver);
        model.addAttribute("earnings", driverService.getDriverEarnings(driver.getId()));
        return "driver/earnings";
    }

    @GetMapping("/profile")
    public String profile(Model model) {
        User current = authHelperService.getCurrentUser();
        DriverDto driver = driverService.getDriverByUserId(current.getId());
        model.addAttribute("driver", driver);
        model.addAttribute("profileForm", UserDto.UpdateRequest.builder()
                .name(driver.getName())
                .phone(driver.getPhone())
                .build());
        return "driver/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") UserDto.UpdateRequest form,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        User current = authHelperService.getCurrentUser();
        if (bindingResult.hasErrors()) {
            model.addAttribute("driver", driverService.getDriverByUserId(current.getId()));
            return "driver/profile";
        }
        userService.updateProfile(current.getId(), form);
        redirectAttributes.addFlashAttribute("successMessage", "Your profile details have been saved.");
        return "redirect:/driver/profile";
    }
}
