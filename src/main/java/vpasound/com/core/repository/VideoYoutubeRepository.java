package vpasound.com.core.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vpasound.com.core.entity.VideoYoutubeEntity;

public interface VideoYoutubeRepository extends JpaRepository<VideoYoutubeEntity, Long> {

    @Query("SELECT v FROM VideoYoutubeEntity v WHERE v.status = :status ORDER BY v.orderBy ASC, v.id DESC")
    List<VideoYoutubeEntity> findAllByStatusOrderByOrderByAscIdDesc(@Param("status") Integer status);

    @Query("SELECT v FROM VideoYoutubeEntity v ORDER BY v.orderBy ASC, v.id DESC")
    List<VideoYoutubeEntity> findAllByOrderByOrderByAscIdDesc();
}
