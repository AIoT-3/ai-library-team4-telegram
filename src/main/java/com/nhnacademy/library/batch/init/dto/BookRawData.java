package com.nhnacademy.library.batch.init.dto;

import lombok.Data;

@Data
public class BookRawData {
    private Long sequenceNo;
    private String isbn;
    private String volumeTitle;
    private String title;
    private String authorName;
    private String publisherName;
    private String firstPublishDate;
    private String additionalSymbolName;
    private String price;
    private String bookContent;
    private String imageUrl;
    private String kdcName;
    private String subtitle;
    private String authorSubstanceName;
    private String editionPublishDate;
    private String internetBookstoreBookExists;
    private String portalSiteBookExists;
    private String isbnNo;
}
