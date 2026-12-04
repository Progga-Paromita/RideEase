package com.kuet.rideease.web;

import com.kuet.rideease.dto.*;
import com.kuet.rideease.entity.PaymentMethod;
import com.kuet.rideease.entity.RideStatus;
import com.kuet.rideease.entity.User;
import com.kuet.rideease.entity.VehicleType;
import com.kuet.rideease.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/passenger")
@RequiredArgsConstructor
public class PassengerWebController {

    private final AuthHelperService authHelperService;
    private final UserService userService;
    private final PlaceService placeService;
    private final PricingService pricingService;
    private final RideService rideService;
    private final ComplaintService complaintService;

    @GetMapping("/home")
    public String home(Model model) {
        User user = authHelperService.getCurrentUser();
        model.addAttribute("user", userService.toDto(user));
        model.addAttribute("activeRide", rideService.getCurrentActiveRideForPassenger().orElse(null));
        model.addAttribute("notifications", userService.getRecentNotifications(user.getId()));
        return "passenger/home";
    }

    @GetMapping("/book")
    public String bookPage(@RequestParam(required = false) Long pickupPlaceId,
                           @RequestParam(required = false) Long dropoffPlaceId,
                           @RequestParam(required = false) VehicleType vehicleType,
                           Model model) {
        User user = authHelperService.getCurrentUser();
        populateBookingModel(user, model);

        RideDto.CreateRequest form = new RideDto.CreateRequest();
        form.setPickupPlaceId(pickupPlaceId);
        form.setDropoffPlaceId(dropoffPlaceId);
        form.setVehicleType(vehicleType != null ? vehicleType : VehicleType.CAR);
        model.addAttribute("bookingForm", form);

        if (pickupPlaceId != null && dropoffPlaceId != null && !pickupPlaceId.equals(dropoffPlaceId)) {
            try {
                FareEstimateDto estimate = pricingService.estimateFare(FareEstimateDto.Request.builder()
                        .pickupPlaceId(pickupPlaceId)
                        .dropoffPlaceId(dropoffPlaceId)
                        .vehicleType(form.getVehicleType())
                        .build());
                model.addAttribute("estimate", estimate);
            } catch (RuntimeException ignored) {
            }
        }
        return "passenger/book";
    }

    @PostMapping("/book")
    public String submitBooking(@Valid @ModelAttribute("bookingForm") RideDto.CreateRequest form,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        User user = authHelperService.getCurrentUser();
        if (bindingResult.hasErrors()) {
            populateBookingModel(user, model);
            return "passenger/book";
        }
        try {
            RideDto created = rideService.createRide(form);
            redirectAttributes.addFlashAttribute("successMessage", "Ride requested.");
            return "redirect:/passenger/track/" + created.getId();
        } catch (RuntimeException ex) {
            populateBookingModel(user, model);
            model.addAttribute("errorMessage", ex.getMessage());
            return "passenger/book";
        }
    }

    @GetMapping("/track/{id}")
    public String trackRide(@PathVariable Long id, Model model) {
        RideDto ride = rideService.getRideById(id);
        model.addAttribute("ride", ride);
        return "passenger/track";
    }

    @PostMapping("/track/{id}/cancel")
    public String cancelRide(@PathVariable Long id,
                             @RequestParam String reason,
                             RedirectAttributes redirectAttributes) {
        try {
            rideService.updateRideStatus(id, RideDto.StatusUpdateRequest.builder()
                    .status(RideStatus.CANCELLED)
                    .reason(reason)
                    .build());
            redirectAttributes.addFlashAttribute("successMessage", "Ride cancelled.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/passenger/track/" + id;
    }

    @PostMapping("/track/{id}/pay")
    public String payRide(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            rideService.createPayment(id, PaymentMethod.CASH);
            redirectAttributes.addFlashAttribute("successMessage", "Cash payment recorded.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/passenger/track/" + id;
    }

    @PostMapping("/track/{id}/rate")
    public String rateRide(@PathVariable Long id,
                           @RequestParam Integer stars,
                           @RequestParam(required = false) String comment,
                           RedirectAttributes redirectAttributes) {
        try {
            rideService.createRating(id, RatingDto.Request.builder()
                    .stars(stars)
                    .comment(comment)
                    .build());
            redirectAttributes.addFlashAttribute("successMessage", "Rating saved.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/passenger/track/" + id;
    }

    @GetMapping("/trips")
    public String trips(Model model) {
        model.addAttribute("trips", rideService.getRidesForCurrentUser());
        return "passenger/trips";
    }

    @GetMapping("/favorites")
    public String favorites(Model model) {
        User user = authHelperService.getCurrentUser();
        model.addAttribute("favorites", userService.getFavoriteLocations(user.getId()));
        model.addAttribute("places", placeService.getActivePlaces());
        model.addAttribute("favoriteForm", new FavoriteLocationDto.Request());
        return "passenger/favorites";
    }

    @PostMapping("/favorites")
    public String addFavorite(@Valid @ModelAttribute("favoriteForm") FavoriteLocationDto.Request form,
                              BindingResult bindingResult,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        User user = authHelperService.getCurrentUser();
        if (bindingResult.hasErrors()) {
            model.addAttribute("favorites", userService.getFavoriteLocations(user.getId()));
            model.addAttribute("places", placeService.getActivePlaces());
            return "passenger/favorites";
        }
        try {
            userService.addFavoriteLocation(user.getId(), form);
            redirectAttributes.addFlashAttribute("successMessage", "Saved to your favorite places.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/passenger/favorites";
    }

    @PostMapping("/favorites/{favId}/delete")
    public String removeFavorite(@PathVariable Long favId, RedirectAttributes redirectAttributes) {
        User user = authHelperService.getCurrentUser();
        try {
            userService.removeFavoriteLocation(user.getId(), favId);
            redirectAttributes.addFlashAttribute("successMessage", "Removed from your favorite places.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/passenger/favorites";
    }

    @GetMapping("/profile")
    public String profile(Model model) {
        User user = authHelperService.getCurrentUser();
        UserDto dto = userService.toDto(user);
        model.addAttribute("user", dto);
        model.addAttribute("favorites", userService.getFavoriteLocations(user.getId()));
        model.addAttribute("profileForm", UserDto.UpdateRequest.builder()
                .name(dto.getName())
                .phone(dto.getPhone())
                .preferredPayment(dto.getPreferredPayment())
                .build());
        return "passenger/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") UserDto.UpdateRequest form,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        User user = authHelperService.getCurrentUser();
        if (bindingResult.hasErrors()) {
            model.addAttribute("user", userService.toDto(user));
            model.addAttribute("favorites", userService.getFavoriteLocations(user.getId()));
            return "passenger/profile";
        }
        try {
            userService.updateProfile(user.getId(), form);
            redirectAttributes.addFlashAttribute("successMessage", "Profile saved.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/passenger/profile";
    }

    @GetMapping("/complaints")
    public String complaints(Model model) {
        model.addAttribute("complaints", complaintService.getComplaintsForCurrentUser());
        model.addAttribute("trips", rideService.getRidesForCurrentUser());
        model.addAttribute("complaintForm", new ComplaintDto.CreateRequest());
        return "passenger/complaints";
    }

    @PostMapping("/complaints")
    public String submitComplaint(@Valid @ModelAttribute("complaintForm") ComplaintDto.CreateRequest form,
                                  BindingResult bindingResult,
                                  RedirectAttributes redirectAttributes,
                                  Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("complaints", complaintService.getComplaintsForCurrentUser());
            model.addAttribute("trips", rideService.getRidesForCurrentUser());
            return "passenger/complaints";
        }
        try {
            complaintService.createComplaint(form);
            redirectAttributes.addFlashAttribute("successMessage", "Message sent.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/passenger/complaints";
    }

    private void populateBookingModel(User user, Model model) {
        model.addAttribute("places", placeService.getActivePlaces());
        model.addAttribute("favorites", userService.getFavoriteLocations(user.getId()));
        model.addAttribute("pricing", pricingService.getPricingSettings());
        model.addAttribute("vehicleTypes", VehicleType.values());
    }
}
