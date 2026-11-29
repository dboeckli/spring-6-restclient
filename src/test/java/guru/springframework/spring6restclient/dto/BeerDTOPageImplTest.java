package guru.springframework.spring6restclient.dto;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;

class BeerDTOPageImplTest {

    private final BeerDTO beer = BeerDTO.builder().beerName("Mango Bobs").build();

    @Test
    void createsPagedResultWithExplicitPageableAndTotal() {
        BeerDTOPageImpl page = new BeerDTOPageImpl(List.of(this.beer), PageRequest.of(1, 5), 12L);

        assertThat(page.getContent()).containsExactly(this.beer);
        assertThat(page.getNumber()).isEqualTo(1);
        assertThat(page.getSize()).isEqualTo(5);
        assertThat(page.getTotalElements()).isEqualTo(12L);
        assertThat(page.getTotalPages()).isEqualTo(3);
    }

    @Test
    void createsUnpagedResultFromContentOnly() {
        BeerDTOPageImpl page = new BeerDTOPageImpl(List.of(this.beer));

        assertThat(page.getContent()).containsExactly(this.beer);
        assertThat(page.getTotalElements()).isEqualTo(1L);
        assertThat(page.getTotalPages()).isEqualTo(1);
        assertThat(page.getPageable().isPaged()).isFalse();
    }

}
