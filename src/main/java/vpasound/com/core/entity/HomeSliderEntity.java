package vpasound.com.core.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Data
@Entity
@Table(name = "vpa_home_sliders")
public class HomeSliderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tab_title", nullable = false)
    private String tabTitle;

    @Column(name = "image_url", nullable = false)
    private String imageUrl;

    @Column(name = "image_alt")
    private String imageAlt;

    @Column(name = "spec_subtitle")
    private String specSubtitle;

    @Column(name = "spec_title", nullable = false)
    private String specTitle;

    @Column(name = "spec_status")
    private String specStatus;

    @Column(name = "spec_box1_label")
    private String specBox1Label;

    @Column(name = "spec_box1_value")
    private String specBox1Value;

    @Column(name = "spec_box1_sub")
    private String specBox1Sub;

    @Column(name = "spec_box2_label")
    private String specBox2Label;

    @Column(name = "spec_box2_value")
    private String specBox2Value;

    @Column(name = "spec_box2_sub")
    private String specBox2Sub;

    @Column(name = "spec_bullets", columnDefinition = "TEXT")
    private String specBullets;

    @Column(name = "spec_cta_text")
    private String specCtaText;

    @Column(name = "spec_cta_url")
    private String specCtaUrl;

    @Column(name = "sort_order")
    private Integer sortOrder = 1;

    @Column(name = "active")
    private Boolean active = true;

    @Transient
    public List<String> getBulletList() {
        if (specBullets == null || specBullets.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(specBullets.split("\\r?\\n"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
