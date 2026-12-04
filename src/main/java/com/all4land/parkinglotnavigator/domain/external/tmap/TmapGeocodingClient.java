package com.all4land.parkinglotnavigator.domain.external.tmap;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public class TmapGeocodingClient {
    private final RestClient restClient;

    public TmapGeocodingClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public Address reverseGeocode(double latitude, double longitude) {
        ReverseResponse response = restClient
                .get()
                .uri(uri -> uri.path("/tmap/geo/reversegeocoding")
                        .queryParam("version", 1)
                        .queryParam("lat", latitude)
                        .queryParam("lon", longitude)
                        .queryParam("coordType", "WGS84GEO")
                        .queryParam("addressType", "A10")
                        .queryParam("newAddressExtend", "N")
                        .build())
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(ReverseResponse.class);
        if (response == null || response.addressInfo() == null) return new Address(null, null, null);
        AddressInfo info = response.addressInfo();
        String lotAddress = info.legalDong() == null
                        || info.legalDong().isBlank()
                        || info.bunji() == null
                        || info.bunji().isBlank()
                ? null
                : Stream.of(info.city_do(), info.gu_gun(), info.legalDong(), info.ri(), info.bunji())
                        .filter(value -> value != null && !value.isBlank())
                        .collect(Collectors.joining(" "));
        if (info.roadName() == null
                || info.roadName().isBlank()
                || info.buildingIndex() == null
                || info.buildingIndex().isBlank()) return new Address(null, lotAddress, null);
        String roadAddress = Stream.of(
                        info.city_do(), info.gu_gun(), info.eup_myun(), info.roadName(), info.buildingIndex())
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining(" "));
        String zipCode = null;
        try {
            ForwardResponse forward = restClient
                    .get()
                    .uri(uri -> uri.path("/tmap/geo/fullAddrGeo")
                            .queryParam("version", 1)
                            .queryParam("addressFlag", "F02")
                            .queryParam("coordType", "WGS84GEO")
                            .queryParam("fullAddr", "{address}")
                            .queryParam("count", 1)
                            .build(roadAddress))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(ForwardResponse.class);
            if (forward != null
                    && forward.coordinateInfo() != null
                    && forward.coordinateInfo().coordinate() != null) {
                zipCode = forward.coordinateInfo().coordinate().stream()
                        .filter(c -> "N51".equals(c.newMatchFlag())
                                && info.roadName().equals(c.newRoadName())
                                && info.buildingIndex().equals(c.newBuildingIndex())
                                && info.gu_gun() != null
                                && info.gu_gun().equals(c.gu_gun()))
                        .map(Coordinate::zipcode)
                        .filter(z -> z != null && z.matches("\\d{5}"))
                        .findFirst()
                        .orElse(null);
            }
        } catch (RestClientException ignored) {
            // 우편번호 조회가 실패해도 도로명주소는 사용할 수 있다.
        }
        return new Address(roadAddress, lotAddress, zipCode);
    }

    public record Address(String roadNameAddress, String lotNumberAddress, String zipCode) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReverseResponse(AddressInfo addressInfo) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AddressInfo(
            String city_do,
            String gu_gun,
            String eup_myun,
            String roadName,
            String buildingIndex,
            String legalDong,
            String ri,
            String bunji) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ForwardResponse(CoordinateInfo coordinateInfo) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CoordinateInfo(List<Coordinate> coordinate) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Coordinate(
            String newMatchFlag, String newRoadName, String newBuildingIndex, String gu_gun, String zipcode) {}
}
