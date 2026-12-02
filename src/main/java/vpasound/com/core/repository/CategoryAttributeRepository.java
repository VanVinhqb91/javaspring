package vpasound.com.core.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import vpasound.com.core.entity.CategoryAttributeEntity;

public interface CategoryAttributeRepository extends JpaRepository<CategoryAttributeEntity, Integer>{
	List<CategoryAttributeEntity> findByCategoryIdInOrderByDisplayOrderAsc(List<Integer> ids);
}
