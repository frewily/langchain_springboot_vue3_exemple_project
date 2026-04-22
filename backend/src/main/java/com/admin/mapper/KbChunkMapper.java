package com.admin.mapper;

import com.admin.entity.KbChunk;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface KbChunkMapper {

    @Select("SELECT * FROM kb_chunk WHERE document_id = #{documentId} ORDER BY chunk_index ASC")
    List<KbChunk> findByDocumentId(Long documentId);

    @Select("SELECT * FROM kb_chunk WHERE id = #{id}")
    KbChunk findById(Long id);

    @Insert("INSERT INTO kb_chunk (document_id, chunk_index, chunk_text, char_count, vector_status) " +
            "VALUES (#{documentId}, #{chunkIndex}, #{chunkText}, #{charCount}, #{vectorStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(KbChunk chunk);

    @Delete("DELETE FROM kb_chunk WHERE document_id = #{documentId}")
    int deleteByDocumentId(Long documentId);
}
