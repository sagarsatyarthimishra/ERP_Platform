//package com.erp.finance_servic.service.invoice;
//
//import com.erp.finance_servic.dto.invoice.request.CreditNoteCreateRequest;
//import com.erp.finance_servic.dto.invoice.request.CreditNoteUpdateRequest;
//import com.erp.finance_servic.dto.invoice.response.CreditNoteResponse;
//import com.erp.finance_servic.dto.storage.FileMetaDto;
//import com.erp.finance_servic.entity.invoice.CreditNote;
//import com.erp.finance_servic.entity.invoice.Invoice;
//import com.erp.finance_servic.entity.invoice.InvoiceStatus;
//import com.erp.finance_servic.repository.invoice.CreditNoteRepository;
//import com.erp.finance_servic.repository.invoice.InvoiceRepository;
//import com.erp.finance_servic.service.external.ExternalServiceClient;
//import com.erp.finance_servic.service.storage.SupabaseStorageService;
//import lombok.RequiredArgsConstructor;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//import org.springframework.web.multipart.MultipartFile;
//
//import java.math.BigDecimal;
//import java.nio.charset.StandardCharsets;
//import java.util.List;
//import java.util.stream.Collectors;
//
//@Service
//@RequiredArgsConstructor
//public class CreditNoteService {
//
//    private final CreditNoteRepository creditNoteRepository;
//    private final InvoiceRepository invoiceRepository;
//    private final ExternalServiceClient externalServiceClient;
//    private final InvoiceService invoiceService; // for recalc
//    private final SupabaseStorageService storageService;
//
//    /**
//     * Create credit note for given invoiceNumber (path variable).
//     * - amount is taken from request (frontend-provided)
//     * - validation: if adjustmentPositive==true -> amount > invoice.total
//     *               if adjustmentPositive==false -> amount < invoice.total
//     */
//    @Transactional
//    public CreditNoteResponse createCreditNoteForInvoice(String invoiceNumber, CreditNoteCreateRequest request, MultipartFile file) {
//        Invoice invoice = invoiceRepository.findByInvoiceNumber(invoiceNumber)
//                .orElseThrow(() -> new RuntimeException("Invoice not found: " + invoiceNumber));
//
//        // Business rule: only for PAID invoices per earlier spec
//        if (invoice.getStatus() != InvoiceStatus.PAID) {
//            throw new IllegalStateException("Credit note can only be created for PAID invoices");
//        }
//
//        // Validate amount present
//        if (request.getAmount() == null) {
//            throw new IllegalArgumentException("Credit note amount must be provided by frontend");
//        }
//
//        BigDecimal invoiceTotal = invoice.getTotal() == null ? BigDecimal.ZERO : invoice.getTotal();
//
//        // Validation rule per your request:
//        Boolean adjPositive = request.getAdjustmentPositive();
//        if (Boolean.TRUE.equals(adjPositive)) {
//            // adjustment positive -> require amount > invoiceTotal
//            if (request.getAmount().compareTo(invoiceTotal) <= 0) {
//                throw new IllegalArgumentException("When adjustmentPositive=true, credit note amount must be greater than invoice total");
//            }
//        } else if (Boolean.FALSE.equals(adjPositive)) {
//            // adjustment negative -> require amount < invoiceTotal
//            if (request.getAmount().compareTo(invoiceTotal) >= 0) {
//                throw new IllegalArgumentException("When adjustmentPositive=false, credit note amount must be less than invoice total");
//            }
//        } // if adjPositive is null, skip this strict validation
//
//        CreditNote creditNote = CreditNote.builder()
//                .creditNoteNumber(request.getCreditNoteNumber())
//                .creditNoteDate(request.getCreditNoteDate())
//                .invoice(invoice)
//                .currency(request.getCurrency())
//                .adjustment(request.getAdjustment())
//                .adjustmentPositive(request.getAdjustmentPositive())
//                .tax(request.getTax())
//                .amount(request.getAmount()) // <-- use frontend provided amount
//                .notes(request.getNotes())
//                .build();
//
//        creditNote = creditNoteRepository.save(creditNote);
//
//        // If file provided, upload and set fileUrl
//        if (file != null && !file.isEmpty()) {
//            String folder = "credit-notes/" + creditNote.getId();
//            FileMetaDto meta = storageService.uploadFile(file, folder, "finance-service");
//            if (meta != null) {
//                creditNote.setFileUrl(meta.getUrl());
//                creditNoteRepository.save(creditNote);
//            }
//        }
//
//        // Apply signed adjustment onto invoice (unchanged behavior)
//        BigDecimal signedAdjustment = signedAdjustmentValue(request.getAdjustment(), request.getAdjustmentPositive());
//        BigDecimal existingAdj = invoice.getAdjustment() == null ? BigDecimal.ZERO : invoice.getAdjustment();
//        invoice.setAdjustment(existingAdj.add(signedAdjustment));
//
//        // Set invoice status to CREDIT_NOTES
//        invoice.setStatus(InvoiceStatus.CREDIT_NOTES);
//
//        // Recalculate invoice totals and persist
//        invoice = invoiceService.recalculateInvoice(invoice);
//        invoiceRepository.save(invoice);
//
//        return mapToCreditNoteResponse(creditNote);
//    }
//
//    public List<CreditNoteResponse> getCreditNotesByInvoiceNumber(String invoiceNumber) {
//        return creditNoteRepository.findByInvoiceInvoiceNumber(invoiceNumber)
//                .stream()
//                .map(this::mapToCreditNoteResponse)
//                .collect(Collectors.toList());
//    }
//
//    @Transactional
//    public String uploadCreditNoteFile(Long creditNoteId, MultipartFile file) {
//        CreditNote creditNote = creditNoteRepository.findById(creditNoteId)
//                .orElseThrow(() -> new RuntimeException("Credit note not found"));
//
//        // delete previous file if exists
//        if (creditNote.getFileUrl() != null && !creditNote.getFileUrl().isBlank()) {
//            try {
//                String prevKey = extractPathFromPublicUrl(creditNote.getFileUrl());
//                if (prevKey != null) storageService.deleteFile(prevKey);
//            } catch (Exception ignored) {}
//        }
//
//        String folder = "credit-notes/" + creditNoteId;
//        FileMetaDto meta = storageService.uploadFile(file, folder, "finance-service");
//        String publicUrl = meta != null ? meta.getUrl() : null;
//
//        if (publicUrl != null) {
//            creditNote.setFileUrl(publicUrl);
//            creditNoteRepository.save(creditNote);
//        }
//        return publicUrl;
//    }
//
//    /**
//     * Update credit note: amount may be changed by frontend. If adjustment changed, update invoice accordingly.
//     * We will enforce same amount-vs-invoiceTotal validation as on create.
//     */
//    @Transactional
//    public CreditNoteResponse updateCreditNote(Long creditNoteId, CreditNoteUpdateRequest request) {
//        CreditNote creditNote = creditNoteRepository.findById(creditNoteId)
//                .orElseThrow(() -> new RuntimeException("Credit note not found"));
//
//        // old signed adjustment
//        BigDecimal oldSignedAdj = signedAdjustmentValue(creditNote.getAdjustment(), creditNote.getAdjustmentPositive());
//
//        // Apply updates to fields
//        if (request.getCreditNoteDate() != null) creditNote.setCreditNoteDate(request.getCreditNoteDate());
//        if (request.getCurrency() != null) creditNote.setCurrency(request.getCurrency());
//        if (request.getAdjustment() != null) creditNote.setAdjustment(request.getAdjustment());
//        if (request.getAdjustmentPositive() != null) creditNote.setAdjustmentPositive(request.getAdjustmentPositive());
//        if (request.getTax() != null) creditNote.setTax(request.getTax());
//        if (request.getNotes() != null) creditNote.setNotes(request.getNotes());
//
//        // If amount provided, validate according to same rule and set it
//        if (request.getAmount() != null) {
//            BigDecimal invoiceTotal = creditNote.getInvoice().getTotal() == null ? BigDecimal.ZERO : creditNote.getInvoice().getTotal();
//
//            Boolean adjPositive = request.getAdjustmentPositive() != null ? request.getAdjustmentPositive() : creditNote.getAdjustmentPositive();
//
//            if (Boolean.TRUE.equals(adjPositive)) {
//                if (request.getAmount().compareTo(invoiceTotal) <= 0) {
//                    throw new IllegalArgumentException("When adjustmentPositive=true, credit note amount must be greater than invoice total");
//                }
//            } else if (Boolean.FALSE.equals(adjPositive)) {
//                if (request.getAmount().compareTo(invoiceTotal) >= 0) {
//                    throw new IllegalArgumentException("When adjustmentPositive=false, credit note amount must be less than invoice total");
//                }
//            }
//            creditNote.setAmount(request.getAmount());
//        }
//
//        creditNote = creditNoteRepository.save(creditNote);
//
//        // new signed adjustment
//        BigDecimal newSignedAdj = signedAdjustmentValue(creditNote.getAdjustment(), creditNote.getAdjustmentPositive());
//        if (newSignedAdj.compareTo(oldSignedAdj) != 0) {
//            Invoice invoice = creditNote.getInvoice();
//            BigDecimal existingAdj = invoice.getAdjustment() == null ? BigDecimal.ZERO : invoice.getAdjustment();
//            // remove old signed adj, add new signed adj
//            invoice.setAdjustment(existingAdj.subtract(oldSignedAdj).add(newSignedAdj));
//            invoice = invoiceService.recalculateInvoice(invoice);
//            invoiceRepository.save(invoice);
//        }
//
//        return mapToCreditNoteResponse(creditNote);
//    }
//
//    @Transactional
//    public void deleteCreditNote(Long creditNoteId) {
//        CreditNote creditNote = creditNoteRepository.findById(creditNoteId)
//                .orElseThrow(() -> new RuntimeException("Credit note not found"));
//
//        // delete attached file if present
//        if (creditNote.getFileUrl() != null && !creditNote.getFileUrl().isBlank()) {
//            try {
//                String key = extractPathFromPublicUrl(creditNote.getFileUrl());
//                if (key != null) storageService.deleteFile(key);
//            } catch (Exception ignored) {}
//        }
//
//        // revert invoice adjustment
//        Invoice invoice = creditNote.getInvoice();
//        BigDecimal signedAdj = signedAdjustmentValue(creditNote.getAdjustment(), creditNote.getAdjustmentPositive());
//        BigDecimal existingAdj = invoice.getAdjustment() == null ? BigDecimal.ZERO : invoice.getAdjustment();
//        invoice.setAdjustment(existingAdj.subtract(signedAdj));
//
//        // Recalculate invoice totals & status
//        invoice = invoiceService.recalculateInvoice(invoice);
//
//        // if there are no other credit notes for this invoice, revert status appropriately
//        boolean otherCreditNotes = creditNoteRepository.findByInvoiceInvoiceNumber(invoice.getInvoiceNumber())
//                .stream()
//                .anyMatch(cn -> !cn.getId().equals(creditNoteId));
//
//        if (!otherCreditNotes) {
//            if (invoice.getUnpaidAmount() != null && invoice.getUnpaidAmount().compareTo(BigDecimal.ZERO) == 0) {
//                invoice.setStatus(InvoiceStatus.PAID);
//            } else {
//                invoice.setStatus(InvoiceStatus.UNPAID);
//            }
//        }
//
//        invoiceRepository.save(invoice);
//
//        creditNoteRepository.delete(creditNote);
//    }
//
//    /* ---------- helpers ---------- */
//
//    private CreditNoteResponse mapToCreditNoteResponse(CreditNote creditNote) {
//        var client = externalServiceClient.getClientById(creditNote.getInvoice().getClientId());
//        var project = externalServiceClient.getProjectById(creditNote.getInvoice().getProjectId());
//
//        return CreditNoteResponse.builder()
//                .id(creditNote.getId())
//                .creditNoteNumber(creditNote.getCreditNoteNumber())
//                .creditNoteDate(creditNote.getCreditNoteDate())
//                .currency(creditNote.getCurrency())
//                .adjustment(creditNote.getAdjustment())
//                .adjustmentPositive(creditNote.getAdjustmentPositive())
//                .tax(creditNote.getTax())
//                .amount(creditNote.getAmount())          // frontend-provided amount
//                .notes(creditNote.getNotes())
//                .fileUrl(creditNote.getFileUrl())
//                .client(client)
//                .project(project)
//                .totalAmount(creditNote.getInvoice().getTotal()) // invoice total AFTER adjustment
//                .createdAt(creditNote.getCreatedAt())
//                .build();
//    }
//
//    private BigDecimal signedAdjustmentValue(BigDecimal adjustment, Boolean positive) {
//        BigDecimal adj = adjustment == null ? BigDecimal.ZERO : adjustment;
//        if (Boolean.FALSE.equals(positive)) return adj.negate();
//        return adj;
//    }
//
//    private String extractPathFromPublicUrl(String publicUrl) {
//        try {
//            if (publicUrl == null || publicUrl.isBlank()) return null;
//            String marker = "/storage/v1/object/public/";
//            int idx = publicUrl.indexOf(marker);
//            if (idx == -1) return null;
//            String after = publicUrl.substring(idx + marker.length());
//            int slash = after.indexOf('/');
//            if (slash == -1) return null;
//            String encodedPath = after.substring(slash + 1); // skip bucket
//            return java.net.URLDecoder.decode(encodedPath, StandardCharsets.UTF_8.name());
//        } catch (Exception ex) {
//            return null;
//        }
//    }
//}
package com.erp.finance_servic.service.invoice;

import com.erp.finance_servic.dto.invoice.request.CreditNoteCreateRequest;
import com.erp.finance_servic.dto.invoice.request.CreditNoteUpdateRequest;
import com.erp.finance_servic.dto.invoice.response.CreditNoteResponse;
import com.erp.finance_servic.dto.storage.FileMetaDto;
import com.erp.finance_servic.entity.invoice.CreditNote;
import com.erp.finance_servic.entity.invoice.Invoice;
import com.erp.finance_servic.entity.invoice.InvoiceStatus;
import com.erp.finance_servic.repository.invoice.CreditNoteRepository;
import com.erp.finance_servic.repository.invoice.InvoiceRepository;
import com.erp.finance_servic.service.external.ExternalServiceClient;
import com.erp.finance_servic.service.storage.SupabaseStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CreditNoteService {

    private final CreditNoteRepository creditNoteRepository;
    private final InvoiceRepository invoiceRepository;
    private final ExternalServiceClient externalServiceClient;
    private final InvoiceService invoiceService; // for recalc/unpaid handling
    private final SupabaseStorageService storageService;

    @Transactional
    public CreditNoteResponse createCreditNoteForInvoice(String invoiceNumber, CreditNoteCreateRequest request, MultipartFile file) {
        Invoice invoice = invoiceRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new RuntimeException("Invoice not found: " + invoiceNumber));

        // Business rule: only allow for PAID invoices if you still want that restriction.
        // If you want to allow for any invoice, remove this check.
        if (invoice.getStatus() != InvoiceStatus.PAID) {
            throw new IllegalStateException("Credit note can only be created for PAID invoices");
        }

        // validate required frontend amount
        if (request.getAmount() == null) {
            throw new IllegalArgumentException("Credit note must include 'amount' (final invoice total provided by frontend)");
        }

        // Save credit note entity (store frontend-provided amount as-is)
        CreditNote creditNote = CreditNote.builder()
                .creditNoteNumber(request.getCreditNoteNumber())
                .creditNoteDate(request.getCreditNoteDate())
                .invoice(invoice)
                .currency(request.getCurrency())
                .adjustment(request.getAdjustment())
                .adjustmentPositive(request.getAdjustmentPositive())
                .tax(request.getTax())
                .amount(request.getAmount())    // save frontend amount directly
                .notes(request.getNotes())
                .build();

        creditNote = creditNoteRepository.save(creditNote);

        // If file provided, upload and attach URL
        if (file != null && !file.isEmpty()) {
            String folder = "credit-notes/" + creditNote.getId();
            FileMetaDto meta = storageService.uploadFile(file, folder, "finance-service");
            if (meta != null) {
                creditNote.setFileUrl(meta.getUrl());
                creditNoteRepository.save(creditNote);
            }
        }

        // --- Adjustment handling:
        // compute adjustmentWithTax = adjustment * (1 + tax/100), then apply sign
        BigDecimal adjustmentPlain = request.getAdjustment() == null ? BigDecimal.ZERO : request.getAdjustment();
        BigDecimal taxPercent = request.getTax() == null ? BigDecimal.ZERO : request.getTax();

        BigDecimal adjustmentWithTax = adjustmentPlain.add(adjustmentPlain.multiply(taxPercent).divide(BigDecimal.valueOf(100)));
        if (adjustmentWithTax == null) adjustmentWithTax = BigDecimal.ZERO;

        BigDecimal signedAdj = Boolean.FALSE.equals(request.getAdjustmentPositive()) ? adjustmentWithTax.negate() : adjustmentWithTax;

        // Set invoice.adjustment to the signed adjustmentWithTax (replace previous adjustment)
        invoice.setAdjustment(signedAdj);

        // Set invoice.total to the frontend-provided final amount (so invoice reflects frontend calculation)
        invoice.setTotal(request.getAmount());

        // Recompute unpaidAmount and status:
        // paidAmount remains as-is; recalc unpaid = total - paid
        BigDecimal paid = invoice.getPaidAmount() == null ? BigDecimal.ZERO : invoice.getPaidAmount();
        BigDecimal unpaid = invoice.getTotal().subtract(paid);
        if (unpaid.compareTo(BigDecimal.ZERO) < 0) unpaid = BigDecimal.ZERO;
        invoice.setUnpaidAmount(unpaid);

        // Status: since this invoice now has credit-notes, set CREDIT_NOTES
        invoice.setStatus(InvoiceStatus.CREDIT_NOTES);

        // Persist invoice after changes
        invoiceRepository.save(invoice);

        return mapToCreditNoteResponse(creditNote);
    }

    public List<CreditNoteResponse> getCreditNotesByInvoiceNumber(String invoiceNumber) {
        return creditNoteRepository.findByInvoiceInvoiceNumber(invoiceNumber)
                .stream()
                .map(this::mapToCreditNoteResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public String uploadCreditNoteFile(Long creditNoteId, MultipartFile file) {
        CreditNote creditNote = creditNoteRepository.findById(creditNoteId)
                .orElseThrow(() -> new RuntimeException("Credit note not found"));

        // delete previous if present
        if (creditNote.getFileUrl() != null && !creditNote.getFileUrl().isBlank()) {
            try {
                String prevKey = extractPathFromPublicUrl(creditNote.getFileUrl());
                if (prevKey != null) storageService.deleteFile(prevKey);
            } catch (Exception ignored) {}
        }

        String folder = "credit-notes/" + creditNoteId;
        FileMetaDto meta = storageService.uploadFile(file, folder, "finance-service");
        String publicUrl = meta != null ? meta.getUrl() : null;

        if (publicUrl != null) {
            creditNote.setFileUrl(publicUrl);
            creditNoteRepository.save(creditNote);
        }
        return publicUrl;
    }

    @Transactional
    public CreditNoteResponse updateCreditNote(Long creditNoteId, CreditNoteUpdateRequest request) {
        // We reuse the create request shape for update (or you can use a separate update DTO)
        CreditNote creditNote = creditNoteRepository.findById(creditNoteId)
                .orElseThrow(() -> new RuntimeException("Credit note not found"));

        // Save previous signed adjustment to allow replacement logic if needed
        BigDecimal oldSignedAdj = signedAdjustmentValue(creditNote.getAdjustment(), creditNote.getAdjustmentPositive());

        // Update stored fields
        if (request.getCreditNoteDate() != null) creditNote.setCreditNoteDate(request.getCreditNoteDate());
        if (request.getCurrency() != null) creditNote.setCurrency(request.getCurrency());
        if (request.getAdjustment() != null) creditNote.setAdjustment(request.getAdjustment());
        if (request.getAdjustmentPositive() != null) creditNote.setAdjustmentPositive(request.getAdjustmentPositive());
        if (request.getTax() != null) creditNote.setTax(request.getTax());
        if (request.getAmount() != null) creditNote.setAmount(request.getAmount());
        if (request.getNotes() != null) creditNote.setNotes(request.getNotes());

        creditNote = creditNoteRepository.save(creditNote);

        // Recompute new signedAdjWithTax from possibly updated fields
        BigDecimal newSignedAdj = signedAdjustmentValue(creditNote.getAdjustment(), creditNote.getAdjustmentPositive(), creditNote.getTax());

        // Apply newSignedAdj to invoice (replace previous adjustment)
        Invoice invoice = creditNote.getInvoice();
        invoice.setAdjustment(newSignedAdj);

        // Set invoice.total to the creditNote.amount (frontend total)
        if (creditNote.getAmount() != null) {
            invoice.setTotal(creditNote.getAmount());
        }

        // Recompute unpaid & status
        BigDecimal paid = invoice.getPaidAmount() == null ? BigDecimal.ZERO : invoice.getPaidAmount();
        BigDecimal unpaid = invoice.getTotal().subtract(paid);
        if (unpaid.compareTo(BigDecimal.ZERO) < 0) unpaid = BigDecimal.ZERO;
        invoice.setUnpaidAmount(unpaid);
        invoice.setStatus(InvoiceStatus.CREDIT_NOTES);

        invoiceRepository.save(invoice);

        return mapToCreditNoteResponse(creditNote);
    }

    @Transactional
    public void deleteCreditNote(Long creditNoteId) {
        CreditNote creditNote = creditNoteRepository.findById(creditNoteId)
                .orElseThrow(() -> new RuntimeException("Credit note not found"));

        // delete attached file if present
        if (creditNote.getFileUrl() != null && !creditNote.getFileUrl().isBlank()) {
            try {
                String key = extractPathFromPublicUrl(creditNote.getFileUrl());
                if (key != null) storageService.deleteFile(key);
            } catch (Exception ignored) {}
        }

        Invoice invoice = creditNote.getInvoice();

        // When deleting, revert invoice.adjustment by subtracting the signed adjustment related to this CN
        BigDecimal signedAdj = signedAdjustmentValue(creditNote.getAdjustment(), creditNote.getAdjustmentPositive(), creditNote.getTax());
        BigDecimal existingAdj = invoice.getAdjustment() == null ? BigDecimal.ZERO : invoice.getAdjustment();
        invoice.setAdjustment(existingAdj.subtract(signedAdj));

        // If there are no other credit notes left for this invoice, you may want to revert invoice.total
        // But since we accept frontend total for each CN, we don't auto-derive prior total.
        // Option: if you want to revert to previous total, you must store history or recalc.
        // Here we'll keep invoice.total unchanged unless you implement a history mechanism.

        // Recompute unpaid & status
        BigDecimal paid = invoice.getPaidAmount() == null ? BigDecimal.ZERO : invoice.getPaidAmount();
        BigDecimal unpaid = invoice.getTotal().subtract(paid);
        if (unpaid.compareTo(BigDecimal.ZERO) < 0) unpaid = BigDecimal.ZERO;
        invoice.setUnpaidAmount(unpaid);

        // If no other credit notes remain, set status depending on unpaid
        boolean otherCN = creditNoteRepository.findByInvoiceInvoiceNumber(invoice.getInvoiceNumber())
                .stream()
                .anyMatch(cn -> !cn.getId().equals(creditNoteId));

        if (!otherCN) {
            if (invoice.getUnpaidAmount().compareTo(BigDecimal.ZERO) == 0) {
                invoice.setStatus(InvoiceStatus.PAID);
            } else {
                invoice.setStatus(InvoiceStatus.UNPAID);
            }
        } else {
            invoice.setStatus(InvoiceStatus.CREDIT_NOTES);
        }

        invoiceRepository.save(invoice);
        creditNoteRepository.delete(creditNote);
    }

    /* ---------- helpers ---------- */

    private CreditNoteResponse mapToCreditNoteResponse(CreditNote creditNote) {
        var client = externalServiceClient.getClientById(creditNote.getInvoice().getClientId());
        var project = externalServiceClient.getProjectById(creditNote.getInvoice().getProjectId());

        return CreditNoteResponse.builder()
                .id(creditNote.getId())
                .creditNoteNumber(creditNote.getCreditNoteNumber())
                .creditNoteDate(creditNote.getCreditNoteDate())
                .currency(creditNote.getCurrency())
                .adjustment(creditNote.getAdjustment())
                .adjustmentPositive(creditNote.getAdjustmentPositive())
                .tax(creditNote.getTax())
                .amount(creditNote.getAmount())          // frontend-provided amount stored
                .notes(creditNote.getNotes())
                .fileUrl(creditNote.getFileUrl())
                .client(client)
                .project(project)
                .totalAmount(creditNote.getInvoice().getTotal()) // invoice.total (will be set to frontend amount)
                .createdAt(creditNote.getCreatedAt())
                .build();
    }

    private BigDecimal signedAdjustmentValue(BigDecimal adjustment, Boolean positive, BigDecimal taxPercent) {
        BigDecimal adj = adjustment == null ? BigDecimal.ZERO : adjustment;
        BigDecimal tax = taxPercent == null ? BigDecimal.ZERO : taxPercent;
        // apply tax on adjustment
        BigDecimal adjWithTax = adj.add(adj.multiply(tax).divide(BigDecimal.valueOf(100)));
        if (Boolean.FALSE.equals(positive)) return adjWithTax.negate();
        return adjWithTax;
    }

    // convenience overload for existing CreditNote fields
    private BigDecimal signedAdjustmentValue(BigDecimal adjustment, Boolean positive) {
        return signedAdjustmentValue(adjustment, positive, BigDecimal.ZERO);
    }

    private String extractPathFromPublicUrl(String publicUrl) {
        try {
            if (publicUrl == null || publicUrl.isBlank()) return null;
            String marker = "/storage/v1/object/public/";
            int idx = publicUrl.indexOf(marker);
            if (idx == -1) return null;
            String after = publicUrl.substring(idx + marker.length());
            int slash = after.indexOf('/');
            if (slash == -1) return null;
            String encodedPath = after.substring(slash + 1); // skip bucket
            return java.net.URLDecoder.decode(encodedPath, StandardCharsets.UTF_8.name());
        } catch (Exception ex) {
            return null;
        }
    }

    public List<CreditNoteResponse> getAll() {
        return creditNoteRepository.findAll().stream().map(this::mapToCreditNoteResponse).collect(Collectors.toList());
    }
}
