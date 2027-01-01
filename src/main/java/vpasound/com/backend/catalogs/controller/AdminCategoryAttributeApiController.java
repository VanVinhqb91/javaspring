package vpasound.com.backend.catalogs.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.CategoryAttributeEntity;
import vpasound.com.core.entity.CategoryEntity;
import vpasound.com.core.repository.CategoryAttributeRepository;
import vpasound.com.core.repository.CategoryRepository;

@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryAttributeApiController {

    private final CategoryAttributeRepository attributeRepository;
    private final CategoryRepository categoryRepository;

    @GetMapping("/attributes")
    public List<AttributeResponse> getAttributesByCategories(@RequestParam List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        
        Set<Integer> allCategoryIds = new LinkedHashSet<>(ids);
        List<CategoryEntity> selectedCategories = categoryRepository.findAllById(ids);
        for (CategoryEntity category : selectedCategories) {
            CategoryEntity currentParent = category.getParent();
            while (currentParent != null) {
                allCategoryIds.add(currentParent.getId());
                currentParent = currentParent.getParent();
            }
        }

        List<CategoryAttributeEntity> attributes = attributeRepository
                .findByCategoryIdInOrderByDisplayOrderAsc(new ArrayList<>(allCategoryIds));

        return attributes.stream()
                .map(attr -> new AttributeResponse(attr.getId(), attr.getAttrName()))
                .distinct()
                .collect(Collectors.toList());
    }

    public record AttributeResponse(Long id, String attrName) {}
}

