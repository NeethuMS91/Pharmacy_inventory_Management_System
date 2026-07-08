package com.Pharmacy.Carepulse.controller;

import com.Pharmacy.Carepulse.model.StorageLocation;
import com.Pharmacy.Carepulse.service.StorageLocationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class StorageLocationController {

    private final StorageLocationService storageLocationService;

    public StorageLocationController(StorageLocationService storageLocationService) {
        this.storageLocationService = storageLocationService;
    }

    @GetMapping({"/stock/storage", "/admin/storage"})
    public String listStorage(Model model, HttpServletRequest request) {
        model.addAttribute("storageLocations", storageLocationService.getAllStorageLocations());
        model.addAttribute("newLocation", new StorageLocation());
        
        String path = request.getRequestURI();
        String prefix = path.startsWith("/admin") ? "/admin" : "/stock";
        model.addAttribute("prefix", prefix);
        
        model.addAttribute("activeMenu", "storage");
        
        return "storage/list";
    }

    @PostMapping({"/stock/storage/add", "/admin/storage/add"})
    public String addStorage(@ModelAttribute("newLocation") StorageLocation location, 
                             HttpServletRequest request, 
                             RedirectAttributes redirectAttributes) {
        String path = request.getRequestURI();
        String prefix = path.startsWith("/admin") ? "/admin" : "/stock";
        try {
            storageLocationService.saveStorageLocation(location);
            redirectAttributes.addFlashAttribute("success", "Storage location created successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:" + prefix + "/storage";
    }

    @PostMapping({"/stock/storage/edit", "/admin/storage/edit"})
    public String editStorage(@ModelAttribute("location") StorageLocation location, 
                              HttpServletRequest request, 
                              RedirectAttributes redirectAttributes) {
        String path = request.getRequestURI();
        String prefix = path.startsWith("/admin") ? "/admin" : "/stock";
        try {
            StorageLocation existing = storageLocationService.getStorageLocationById(location.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Storage location not found"));
            existing.setRack(location.getRack());
            existing.setShelf(location.getShelf());
            
            if (location.getCapacity() < existing.getOccupied()) {
                throw new IllegalArgumentException("Capacity cannot be less than currently occupied quantity (" + existing.getOccupied() + " tablets)!");
            }
            existing.setCapacity(location.getCapacity());
            
            storageLocationService.saveStorageLocation(existing);
            redirectAttributes.addFlashAttribute("success", "Storage location updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:" + prefix + "/storage";
    }

    @GetMapping({"/stock/storage/delete/{id}", "/admin/storage/delete/{id}"})
    public String deleteStorage(@PathVariable("id") Long id, 
                                HttpServletRequest request, 
                                RedirectAttributes redirectAttributes) {
        String path = request.getRequestURI();
        String prefix = path.startsWith("/admin") ? "/admin" : "/stock";
        try {
            storageLocationService.deleteStorageLocation(id);
            redirectAttributes.addFlashAttribute("success", "Storage location deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:" + prefix + "/storage";
    }
}
