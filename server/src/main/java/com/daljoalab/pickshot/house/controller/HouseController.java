package com.daljoalab.pickshot.house.controller;

import com.daljoalab.pickshot.global.security.CurrentUser;
import com.daljoalab.pickshot.global.security.FirebasePrincipal;
import com.daljoalab.pickshot.house.dto.CreateHouseRequest;
import com.daljoalab.pickshot.house.dto.HouseResponse;
import com.daljoalab.pickshot.house.dto.UpdateHouseRequest;
import com.daljoalab.pickshot.house.service.HouseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/houses")
public class HouseController {

    private final HouseService houseService;

    public HouseController(HouseService houseService) {
        this.houseService = houseService;
    }

    @GetMapping
    public List<HouseResponse> list(@CurrentUser FirebasePrincipal user) {
        return houseService.list(user.uid());
    }

    @GetMapping("/{houseId}")
    public HouseResponse get(@CurrentUser FirebasePrincipal user, @PathVariable("houseId") String houseId) {
        return houseService.get(user.uid(), houseId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HouseResponse create(@CurrentUser FirebasePrincipal user, @Valid @RequestBody CreateHouseRequest req) {
        return houseService.create(user.uid(), req);
    }

    @PatchMapping("/{houseId}")
    public HouseResponse update(@CurrentUser FirebasePrincipal user, @PathVariable("houseId") String houseId,
                                @Valid @RequestBody UpdateHouseRequest req) {
        return houseService.update(user.uid(), houseId, req);
    }

    @DeleteMapping("/{houseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser FirebasePrincipal user, @PathVariable("houseId") String houseId) {
        houseService.delete(user.uid(), houseId);
    }
}
