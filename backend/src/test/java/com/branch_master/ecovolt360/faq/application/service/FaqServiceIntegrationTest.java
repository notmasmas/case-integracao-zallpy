package com.branch_master.ecovolt360.faq.application.service;

import com.branch_master.ecovolt360.AbstractIntegrationTest;
import com.branch_master.ecovolt360.faq.application.dto.FaqDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O título assertado é inserido por {@code V14__insert-demo-faqs.sql}.
 */
@Transactional
class FaqServiceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private FaqService faqService;

    @Test
    void shouldListSeededFaqs() {
        List<FaqDTO> faqs = faqService.listFaqs();

        assertFalse(faqs.isEmpty());
        assertTrue(faqs.stream().anyMatch(faq ->
                faq.title().equals("Quais são os benefícios de instalar energia solar?")));
    }
}
