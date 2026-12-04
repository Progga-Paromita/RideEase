package com.kuet.rideease.web;

import com.kuet.rideease.dto.ComplaintDto;
import com.kuet.rideease.dto.DriverDto;
import com.kuet.rideease.dto.PlaceDto;
import com.kuet.rideease.dto.PricingSettingsDto;
import com.kuet.rideease.dto.UserDto;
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

import java.util.List;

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
        model.addAttribute("pendingDrivers", driverService.getPendingDrivers().stream().limit(5).toList());
        List<ComplaintDto> openComplaints = complaintService.getComplaintsForCurrentUser().stream()
                .filter(c -> c.getStatus() == ComplaintStatus.OPEN)
                .limit(5)
                .toList();
        model.addAttribute("openComplaints", openComplaints);
        return "admin/dashboard";
    }

    @PostMapping("/users/{id}/status")
    public String updateUserStatus(@PathVariable Long id,
                                   @RequestParam boolean active,
                                   @RequestParam(required = false, defaultValue = "/admin/drivers") String returnTo,
                                   RedirectAttributes redirectAttributes) {
        userService.updateAccountStatus(id, active);
        redirectAttributes.addFlashAttribute("successMessage",
                active ? "Account reactivated." : "Account paused.");
        String safeTarget = returnTo.startsWith("/admin/") ? returnTo : "/admin/drivers";
        return "redirect:" + safeTarget;
    }

    @GetMapping("/drivers")
    public String drivers(@RequestParam(required = false) String accountQuery, Model model) {
        model.addAttribute("pendingDrivers", driverService.getPendingDrivers());
        model.addAttribute("allDrivers", driverService.getAllDrivers());
        applyAccountSearch(accountQuery, model);
        return "admin/drivers";
    }

    @PostMapping("/drivers/{id}/approve")
    public String approveDriver(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        driverService.updateApproval(id, DriverDto.ApprovalRequest.builder()
                .status(ApprovalStatus.APPROVED)
                .build());
        redirectAttributes.addFlashAttribute("successMessage", "Driver approved.");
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
            redirectAttributes.addFlashAttribute("successMessage", "Application declined.");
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
        redirectAttributes.addFlashAttribute("successMessage", "Prices saved.");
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
            redirectAttributes.addFlashAttribute("successMessage", "Place added.");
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
            redirectAttributes.addFlashAttribute("errorMessage", "Check place name and coordinates.");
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
    public String complaints(@RequestParam(required = false) Long openId,
                             @RequestParam(required = false) String accountQuery,
                             Model model) {
        List<ComplaintDto> all = complaintService.getComplaintsForCurrentUser();
        model.addAttribute("complaints", all);
        if (openId != null) {
            ComplaintDto selected = complaintService.getComplaintById(openId);
            model.addAttribute("selectedComplaint", selected);
            model.addAttribute("complaintAccount", userService.getUserById(selected.getUserId()));
        }
        applyAccountSearch(accountQuery, model);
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
                markResolved ? "Reply sent and resolved." : "Reply saved.");
        return "redirect:/admin/complaints?openId=" + id;
    }

    private void applyAccountSearch(String accountQuery, Model model) {
        model.addAttribute("accountSearchPerformed", false);
        if (accountQuery == null || accountQuery.isBlank()) {
            return;
        }
        String q = accountQuery.trim().toLowerCase();
        model.addAttribute("accountQuery", accountQuery.trim());
        UserDto match = userService.getAllUsers().stream()
                .filter(u -> u.getUserTypes() == null || !u.getUserTypes().contains("Admin"))
                .filter(u -> (u.getEmail() != null && u.getEmail().toLowerCase().contains(q))
                        || (u.getPhone() != null && u.getPhone().toLowerCase().contains(q)))
                .findFirst()
                .orElse(null);
        model.addAttribute("searchedAccount", match);
        model.addAttribute("accountSearchPerformed", true);
    }
}
