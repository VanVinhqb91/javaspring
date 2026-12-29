package vpasound.com.core.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vpasound.com.core.entity.HomeSliderEntity;
import java.util.List;

public interface HomeSliderRepository extends JpaRepository<HomeSliderEntity, Long> {
    List<HomeSliderEntity> findAllByOrderBySortOrderAscIdAsc();
    List<HomeSliderEntity> findByActiveTrueOrderBySortOrderAscIdAsc();
}
