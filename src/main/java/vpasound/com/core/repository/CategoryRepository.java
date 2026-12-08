package vpasound.com.core.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vpasound.com.core.entity.CategoryEntity;

public interface CategoryRepository extends JpaRepository<CategoryEntity, Integer>{
	List<CategoryEntity> findByParentIsNull();
	
	List<CategoryEntity> findAllByStatus(Integer status);
	
	List<CategoryEntity> findAllByParentIsNullAndStatus(Integer status);
	
	@Query("SELECT c FROM CategoryEntity c WHERE c.status = 1 AND c.homePosition BETWEEN 1 AND 6 ORDER BY c.homePosition ASC")
	List<CategoryEntity> findHomeGridCategories();
	
	long countByStatus(Integer status);
	
	// Lấy tất cả danh mục cha (parent IS NULL) đang bật, sắp xếp theo orderBy
	@Query("SELECT c FROM CategoryEntity c WHERE c.parent IS NULL AND c.status = 1 ORDER BY c.id ASC")
	List<CategoryEntity> findAllRootCategories();
	
	// Lấy danh sách danh mục con của 1 danh mục cha
	@Query("SELECT c FROM CategoryEntity c WHERE c.parent.id = :parentId AND c.status = 1 ORDER BY c.id ASC")
	List<CategoryEntity> findSubCategoriesByParentId(@Param("parentId") Integer parentId);

}
