package com.assessment.platform.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "tmt_layouts")
public class TmtLayout {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "part_type", nullable = false)
    private String partType;

    @Column(nullable = false)
    private String version;

    @Column(name = "canvas_width", nullable = false)
    private int canvasWidth;

    @Column(name = "canvas_height", nullable = false)
    private int canvasHeight;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private List<Map<String, Object>> nodes;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public String getPartType() { return partType; }
    public String getVersion() { return version; }
    public int getCanvasWidth() { return canvasWidth; }
    public int getCanvasHeight() { return canvasHeight; }
    public List<Map<String, Object>> getNodes() { return nodes; }
    public boolean isActive() { return active; }
}

