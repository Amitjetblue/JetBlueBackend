package com.example.airportreference.common.reference;

import com.example.airportreference.common.ResourceNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReferenceResourceRegistryTest {
    @Test
    void resolvesOnlyRegisteredResourceNames() {
        ReferenceDataResource countries = resource("countries");
        ReferenceResourceRegistry registry = new ReferenceResourceRegistry(List.of(countries));

        assertThat(registry.get("countries")).isSameAs(countries);
        assertThatThrownBy(() -> registry.get("unknown"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Reference resource not found: unknown");
    }

    @Test
    void rejectsDuplicateResourceNamesAtConstruction() {
        assertThatThrownBy(() -> new ReferenceResourceRegistry(List.of(
                resource("countries"),
                resource("countries")
        )))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Duplicate reference resource name: countries");
    }

    @Test
    void rejectsInvalidResourceNamesAtConstruction() {
        assertThatThrownBy(() -> new ReferenceResourceRegistry(List.of(resource("Countries"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Invalid reference resource name: Countries");
        assertThatThrownBy(() -> new ReferenceResourceRegistry(List.of(resource(null))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Invalid reference resource name: null");
    }

    private ReferenceDataResource resource(String name) {
        ReferenceDataResource resource = mock(ReferenceDataResource.class);
        when(resource.resourceName()).thenReturn(name);
        return resource;
    }
}
