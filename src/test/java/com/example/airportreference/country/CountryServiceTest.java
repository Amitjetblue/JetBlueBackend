package com.example.airportreference.country;

import com.example.airportreference.common.ConflictException;
import com.example.airportreference.common.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CountryServiceTest {
    private final CountryRepository repository = mock(CountryRepository.class);
    private final CountryService countryService = new CountryService(repository);

    @Test
    void listsCountriesInRepositoryOrder() {
        Country country = mock(Country.class);
        when(country.getId()).thenReturn(1L);
        when(country.getCountryCode()).thenReturn("US");
        when(country.getCountryName()).thenReturn("United States");
        when(repository.findAllByOrderByCountryNameAsc()).thenReturn(List.of(country));

        assertThat(countryService.list())
                .containsExactly(new CountryResponse(1L, "US", "United States"));
    }

    @Test
    void returnsCountryResponseForExistingId() {
        when(repository.findById(8L))
                .thenReturn(Optional.of(Country.create("US", "United States")));

        CountryResponse response = countryService.get(8L);

        assertThat(response.countryCode()).isEqualTo("US");
        assertThat(response.countryName()).isEqualTo("United States");
    }

    @Test
    void createsCountryWithNormalizedCodeAndTrimmedName() {
        when(repository.saveAndFlush(any(Country.class))).thenAnswer(invocation -> {
            Country country = invocation.getArgument(0);
            return country;
        });

        CountryResponse response = countryService.create(new CountryRequest(" us ", " United States "));

        assertThat(response.countryCode()).isEqualTo("US");
        assertThat(response.countryName()).isEqualTo("United States");
        verify(repository).existsByCountryCode("US");
    }

    @Test
    void rejectsDuplicateCountryCode() {
        when(repository.existsByCountryCode("US")).thenReturn(true);

        assertThatThrownBy(() -> countryService.create(new CountryRequest("us", "United States")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Country code already exists: US");
    }

    @Test
    void translatesPersistenceConflictWhenCreatingCountry() {
        when(repository.saveAndFlush(any(Country.class)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));

        assertThatThrownBy(() -> countryService.create(new CountryRequest("US", "United States")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Country code already exists or the record conflicts with reference data.");
    }

    @Test
    void updatesCountryAndChecksCodeAgainstOtherRecords() {
        Country existing = Country.create("US", "Old Name");
        when(repository.findById(4L)).thenReturn(Optional.of(existing));
        when(repository.saveAndFlush(any(Country.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CountryResponse response = countryService.update(4L, new CountryRequest("ca", "Canada"));

        assertThat(response.countryCode()).isEqualTo("CA");
        assertThat(response.countryName()).isEqualTo("Canada");
        verify(repository).existsByCountryCodeAndIdNot("CA", 4L);
    }

    @Test
    void returnsNotFoundForUnknownCountryId() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> countryService.get(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Country not found: 99");
    }

    @Test
    void rejectsUpdateWhenCountryCodeBelongsToAnotherRecord() {
        when(repository.findById(4L)).thenReturn(Optional.of(Country.create("US", "United States")));
        when(repository.existsByCountryCodeAndIdNot("CA", 4L)).thenReturn(true);

        assertThatThrownBy(() -> countryService.update(4L, new CountryRequest("ca", "Canada")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Country code already exists: CA");
    }

    @Test
    void returnsConflictWhenCountryIsStillReferenced() {
        Country existing = Country.create("US", "United States");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        org.mockito.Mockito.doThrow(new DataIntegrityViolationException("foreign key"))
                .when(repository).flush();

        assertThatThrownBy(() -> countryService.delete(1L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Country is referenced by other records and cannot be deleted.");
    }

    @Test
    void deletesCountryWhenItIsNotReferenced() {
        Country country = Country.create("US", "United States");
        when(repository.findById(1L)).thenReturn(Optional.of(country));

        countryService.delete(1L);

        verify(repository).delete(country);
        verify(repository).flush();
    }
}
