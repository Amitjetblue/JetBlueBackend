package com.example.airportreference.airport;

import com.example.airportreference.common.ConflictException;
import com.example.airportreference.common.InvalidReferenceException;
import com.example.airportreference.common.ResourceNotFoundException;
import com.example.airportreference.country.Country;
import com.example.airportreference.country.CountryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AirportServiceTest {
    @Mock
    private AirportRepository airportRepository;

    @Mock
    private CountryRepository countryRepository;

    @Mock
    private Country country;

    private AirportService airportService;

    @BeforeEach
    void setUp() {
        airportService = new AirportService(airportRepository, countryRepository);
        lenient().when(country.getCountryCode()).thenReturn("US");
    }

    @Test
    void listsAirportsWithTrimmedFiltersAndPagination() {
        Airport airport = airport("JFK", "John F. Kennedy International Airport");
        when(airportRepository.search("JFK", "US", PageRequest.of(1, 10)))
                .thenReturn(new PageImpl<>(List.of(airport), PageRequest.of(1, 10), 11));

        PageResponse<AirportResponse> response = airportService.list(" JFK ", " US ", 1, 10);

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).airportCode()).isEqualTo("JFK");
        assertThat(response.totalElements()).isEqualTo(11);
        assertThat(response.totalPages()).isEqualTo(2);
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(10);
        verify(airportRepository).search("JFK", "US", PageRequest.of(1, 10));
    }

    @Test
    void convertsBlankListFiltersToNull() {
        when(airportRepository.search(null, null, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of()));

        PageResponse<AirportResponse> response = airportService.list("  ", null, 0, 20);

        assertThat(response.items()).isEmpty();
        assertThat(response.totalElements()).isZero();
        verify(airportRepository).search(null, null, PageRequest.of(0, 20));
    }

    @Test
    void getsAirportById() {
        when(airportRepository.findById(7L)).thenReturn(Optional.of(airport("JFK", "JFK Airport")));

        AirportResponse response = airportService.get(7L);

        assertThat(response.airportCode()).isEqualTo("JFK");
        assertThat(response.countryCode()).isEqualTo("US");
    }

    @Test
    void createsAirportAfterNormalizingCodesAndOptionalText() {
        when(country.getCountryCode()).thenReturn("US");
        when(countryRepository.findByCountryCode("US")).thenReturn(Optional.of(country));
        when(airportRepository.saveAndFlush(any(Airport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AirportRequest request = new AirportRequest(
                " jfk ",
                " John F. Kennedy International Airport ",
                " INTERNATIONAL ",
                " us ",
                " NY ",
                " NYC ",
                true,
                " KJFK ",
                new BigDecimal("40.6413"),
                new BigDecimal("-73.7781"),
                " America/New_York "
        );

        AirportResponse response = airportService.create(request);

        ArgumentCaptor<Airport> airportCaptor = ArgumentCaptor.forClass(Airport.class);
        verify(airportRepository).saveAndFlush(airportCaptor.capture());
        Airport saved = airportCaptor.getValue();
        assertThat(saved.getAirportCode()).isEqualTo("JFK");
        assertThat(saved.getIataAirportName()).isEqualTo("John F. Kennedy International Airport");
        assertThat(saved.getAirportTypeCode()).isEqualTo("INTERNATIONAL");
        assertThat(saved.getCountry()).isSameAs(country);
        assertThat(saved.getStateProvinceCode()).isEqualTo("NY");
        assertThat(saved.getCityCode()).isEqualTo("NYC");
        assertThat(saved.getIcaoAirportCode()).isEqualTo("KJFK");
        assertThat(saved.getTimezone()).isEqualTo("America/New_York");
        assertThat(response.airportCode()).isEqualTo("JFK");
        verify(countryRepository).findByCountryCode("US");
    }

    @Test
    void rejectsDuplicateAirportCodeBeforeCountryLookup() {
        when(airportRepository.existsByAirportCode("JFK")).thenReturn(true);

        assertThatThrownBy(() -> airportService.create(request("jfk")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("JFK");

        verifyNoInteractions(countryRepository);
        verify(airportRepository, never()).saveAndFlush(any(Airport.class));
    }

    @Test
    void rejectsUnknownCountryReference() {
        when(countryRepository.findByCountryCode("IN")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> airportService.create(request("MAA", "in")))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessage("Country code does not exist: IN");
        verify(airportRepository, never()).saveAndFlush(any(Airport.class));
    }

    @Test
    void translatesDatabaseUniquenessRaceToConflict() {
        when(countryRepository.findByCountryCode("US")).thenReturn(Optional.of(country));
        when(airportRepository.saveAndFlush(any(Airport.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> airportService.create(request("JFK")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Airport code already exists");
    }

    @Test
    void updatesExistingAirportAndAllowsItsCurrentCode() {
        Airport existing = airport("JFK", "Old name");
        when(airportRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(airportRepository.existsByAirportCodeAndIdNot("JFK", 7L)).thenReturn(false);
        when(countryRepository.findByCountryCode("US")).thenReturn(Optional.of(country));
        when(airportRepository.saveAndFlush(existing)).thenReturn(existing);

        AirportResponse response = airportService.update(7L, request(" jfk "));

        assertThat(response.airportCode()).isEqualTo("JFK");
        assertThat(existing.getIataAirportName()).isEqualTo("John F. Kennedy International Airport");
        verify(airportRepository).existsByAirportCodeAndIdNot("JFK", 7L);
    }

    @Test
    void rejectsUpdateWhenCodeBelongsToAnotherAirport() {
        when(airportRepository.findById(7L)).thenReturn(Optional.of(airport("OLD", "Old name")));
        when(airportRepository.existsByAirportCodeAndIdNot("JFK", 7L)).thenReturn(true);

        assertThatThrownBy(() -> airportService.update(7L, request("JFK")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("JFK");
        verify(countryRepository, never()).findByCountryCode(anyString());
    }

    @Test
    void deletesExistingAirport() {
        Airport existing = airport("JFK", "JFK Airport");
        when(airportRepository.findById(7L)).thenReturn(Optional.of(existing));

        airportService.delete(7L);

        verify(airportRepository).delete(existing);
    }

    @Test
    void throwsNotFoundForMissingGetUpdateAndDeleteTargets() {
        when(airportRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> airportService.get(42L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Airport not found: 42");
        assertThatThrownBy(() -> airportService.update(42L, request("JFK")))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> airportService.delete(42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Airport airport(String code, String name) {
        return Airport.create(
                code, name, null, country, null, null, true,
                null, null, null, null
        );
    }

    private AirportRequest request(String airportCode) {
        return request(airportCode, "US");
    }

    private AirportRequest request(String airportCode, String countryCode) {
        return new AirportRequest(
                airportCode,
                "John F. Kennedy International Airport",
                null,
                countryCode,
                null,
                null,
                true,
                null,
                null,
                null,
                null
        );
    }
}
