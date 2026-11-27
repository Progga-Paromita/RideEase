package com.kuet.rideease.web;

import com.kuet.rideease.dto.ComplaintDto;
import com.kuet.rideease.dto.DriverDto;
import com.kuet.rideease.dto.PlaceDto;
import com.kuet.rideease.dto.PricingSettingsDto;
import com.kuet.rideease.entity.ApprovalStatus;
import com.kuet.rideease.entity.ComplaintStatus;
import com.kuet.rideease.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminWebController {

    private final StatisticsService statisticsService;
    private final UserService userService;
    private final DriverService driverService;
    private final PricingService pricingService;
    private final PlaceService placeService;
    private final ComplaintService complaintService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("stats", statisticsService.getDashboardStatistics());
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userService.getAllUsers());
        return "admin/users";
    }

    @PostMapping("/users/{id}/status")
    public String updateUserStatus(@PathVariable Long id,
                                   @RequestParam boolean active,
                                   RedirectAttributes redirectAttributes) {
        userService.updateAccountStatus(id, active);
        redirectAttributes.addFlashAttribute("successMessage",
                active ? "Account reactivated." : "Account paused.");
        return "redirect:/admin/users";
    }

    @GetMapping("/drivers")
    public String drivers(Model model) {
        model.addAttribute("pendingDrivers", driverService.getPendingDrivers());
        model.addAttribute("allDrivers", driverService.getAllDrivers());
        return "admin/drivers";
    }

    @PostMapping("/drivers/{id}/approve")
    public String approveDriver(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        driverService.updateApproval(id, DriverDto.ApprovalRequest.builder()
                .status(ApprovalStatus.APPROVED)
                .build());
        redirectAttributes.addFlashAttribute("successMessage", "Driver application approved.");
        return "redirect:/admin/drivers";
    }

    @PostMapping("/drivers/{id}/reject")
    public String rejectDriver(@PathVariable Long id,
                               @RequestParam String reason,
                               RedirectAttributes redirectAttributes) {
        try {
            driverService.updateApproval(id, DriverDto.ApprovalRequest.builder()
                    .status(ApprovalStatus.REJECTED)
                    .reason(reason)
                    .build());
            redirectAttributes.addFlashAttribute("successMessage", "Driver application declined.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/drivers";
    }

    @GetMapping("/prices")
    public String prices(Model model) {
        PricingSettingsDto current = pricingService.getPricingSettings();
        model.addAttribute("pricing", current);
        if (!model.containsAttribute("priceForm")) {
            model.addAttribute("priceForm", PricingSettingsDto.Request.builder()
                    .baseFare(current.getBaseFare())
                    .bikePerKm(current.getBikePerKm())
                    .carPerKm(current.getCarPerKm())
                    .commissionPercent(current.getCommissionPercent())
                    .build());
        }
        return "admin/prices";
    }

    @PostMapping("/prices")
    public String savePrices(@Valid @ModelAttribute("priceForm") PricingSettingsDto.Request form,
                             BindingResult bindingResult,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("pricing", pricingService.getPricingSettings());
            return "admin/prices";
        }
        pricingService.updatePricingSettings(form);
        redirectAttributes.addFlashAttribute("successMessage", "Fare and commission prices updated.");
        return "redirect:/admin/prices";
    }

    @GetMapping("/places")
    public String places(@RequestParam(required = false) Long editId, Model model) {
        model.addAttribute("places", placeService.getAllPlaces());
        if (!model.containsAttribute("placeForm")) {
            model.addAttribute("placeForm", PlaceDto.Request.builder().active(true).build());
        }
        if (editId != null) {
            PlaceDto editTarget = placeService.getPlaceById(editId);
            model.addAttribute("editPlaceId", editId);
            model.addAttribute("editForm", PlaceDto.Request.builder()
                    .name(editTarget.getName())
                    .area(editTarget.getArea())
                    .latitude(editTarget.getLatitude())
                    .longitude(editTarget.getLongitude())
                    .active(editTarget.isActive())
                    .build());
        }
        return "admin/places";
    }

    @PostMapping("/places")
    public String createPlace(@Valid @ModelAttribute("placeForm") PlaceDto.Request form,
                              BindingResult bindingResult,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("places", placeService.getAllPlaces());
            return "admin/places";
        }
        try {
            placeService.createPlace(form);
            redirectAttributes.addFlashAttribute("successMessage", "New place added.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/places";
    }

    @PostMapping("/places/{id}/edit")
    public String updatePlace(@PathVariable Long id,
                              @Valid @ModelAttribute("editForm") PlaceDto.Request form,
                              BindingResult bindingResult,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please check the place name and coordinates.");
            return "redirect:/admin/places?editId=" + id;
        }
        try {
            placeService.updatePlace(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Place updated.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/places";
    }

    @PostMapping("/places/{id}/delete")
    public String deletePlace(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            placeService.deletePlace(id);
            redirectAttributes.addFlashAttribute("successMessage", "Place removed.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/places";
    }

    @GetMapping("/complaints")
    public String complaints(@RequestParam(required = false) Long openId, Model model) {
        model.addAttribute("complaints", complaintService.getComplaintsForCurrentUser());
        if (openId != null) {
            model.addAttribute("selectedComplaint", complaintService.getComplaintById(openId));
        }
        return "admin/complaints";
    }

    @PostMapping("/complaints/{id}/reply")
    public String replyComplaint(@PathVariable Long id,
                                 @RequestParam String adminReply,
                                 @RequestParam(defaultValue = "true") boolean markResolved,
                                 RedirectAttributes redirectAttributes) {
        complaintService.updateComplaint(id, ComplaintDto.UpdateRequest.builder()
                .adminReply(adminReply)
                .status(markResolved ? ComplaintStatus.RESOLVED : ComplaintStatus.OPEN)
                .build());
        redirectAttributes.addFlashAttribute("successMessage",
                markResolved ? "Reply sent and message marked as resolved." : "Reply saved.");
        return "redirect:/admin/complaints?openId=" + id;
    }
}
