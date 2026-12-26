package com.MoonCrest.journalApp.Entity;

import lombok.*;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotBlank;

@Document(collection = "journalEntry")
@CompoundIndex(
        name = "owner_date_idx",
        def = "{ 'owner': 1, 'date': -1 }"
)
@Data
@NoArgsConstructor
public class JournalEntry implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private ObjectId id;

    @NotBlank(message = "Title is required")
    private String title;

    private String content;

    private String owner;

    private LocalDateTime date;



}
