package com.all4land.parkinglotnavigator.domain.place.controller;

import com.all4land.parkinglotnavigator.domain.external.tmap.TmapGeocodingClient;
import com.all4land.parkinglotnavigator.global.exception.BusinessException;
import com.all4land.parkinglotnavigator.global.response.ApiResDTO;
import com.all4land.parkinglotnavigator.global.response.EnCmmErrCode;
import com.all4land.parkinglotnavigator.global.response.EnCmmScssCode;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PlaceAddressController {
    private final TmapGeocodingClient tmapGeocodingClient;

    @GetMapping("/api/places/reverse-geocode")
    public ApiResDTO<TmapGeocodingClient.Address> reverseGeocode(
            @RequestParam double latitude, @RequestParam double longitude) {
        if (!Double.isFinite(latitude)
                || latitude < -90
                || latitude > 90
                || !Double.isFinite(longitude)
                || longitude < -180
                || longitude > 180) {
            throw new BusinessException(EnCmmErrCode.VALIDATION_ERROR, "좌표를 확인해주세요.");
        }
        return ApiResDTO.success(EnCmmScssCode.OK, tmapGeocodingClient.reverseGeocode(latitude, longitude));
    }
}
