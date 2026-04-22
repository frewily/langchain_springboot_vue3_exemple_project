package com.admin.controller;

import com.admin.dto.Result;
import com.admin.entity.AiModelConfig;
import com.admin.mapper.AiModelConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai/model-config")
@RequiredArgsConstructor
public class AiModelConfigController {

    private final AiModelConfigMapper modelConfigMapper;

    @GetMapping
    public Result<List<AiModelConfig>> list() {
        return Result.success(modelConfigMapper.findAll());
    }

    @GetMapping("/enabled")
    public Result<List<AiModelConfig>> listEnabled() {
        return Result.success(modelConfigMapper.findAllEnabled());
    }

    @PostMapping
    public Result<Void> create(@RequestBody AiModelConfig config) {
        if (Boolean.TRUE.equals(config.getIsDefault())) {
            modelConfigMapper.clearDefault();
        }
        modelConfigMapper.insert(config);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@RequestBody AiModelConfig config) {
        if (Boolean.TRUE.equals(config.getIsDefault())) {
            modelConfigMapper.clearDefault();
        }
        modelConfigMapper.update(config);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        modelConfigMapper.deleteById(id);
        return Result.success();
    }
}
