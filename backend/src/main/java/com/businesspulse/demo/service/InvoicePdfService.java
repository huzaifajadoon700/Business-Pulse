
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Invoice;
import com.businesspulse.demo.entity.InvoiceItem;
import com.businesspulse.demo.entity.InvoicePayment;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

@Service
public class InvoicePdfService {

    private final InvoiceService invoiceService;

    public InvoicePdfService(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }
    @Transactional(readOnly = true)
    public byte[] generateInvoicePdf(Long invoiceId) {

        Invoice invoice = invoiceService.getInvoiceById(invoiceId);

        // Load lazy relationships while the transaction is active
        invoice.getCustomer().getName();
        invoice.getItems().size();
        invoice.getPayments().size();

        try (ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            Document document = new Document();
            PdfWriter.getInstance(document, outputStream);

            document.open();

            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    22,
                    new Color(31, 78, 121)
            );

            Font headingFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    12
            );

            Font normalFont = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    10
            );

            Font smallFont = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    9
            );

            // Header
            Paragraph title = new Paragraph(
                    "INVOICE",
                    titleFont
            );

            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(18);
            document.add(title);

            // Invoice information
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setWidths(new float[]{1, 1});

            PdfPCell invoiceInfo = new PdfPCell();
            invoiceInfo.setBorder(PdfPCell.NO_BORDER);
            invoiceInfo.addElement(
                    new Paragraph(
                            "Invoice No: " + invoice.getInvoiceNumber(),
                            headingFont
                    )
            );
            invoiceInfo.addElement(
                    new Paragraph(
                            "Invoice Date: " +
                                    invoice.getInvoiceDate(),
                            normalFont
                    )
            );
            invoiceInfo.addElement(
                    new Paragraph(
                            "Due Date: " + invoice.getDueDate(),
                            normalFont
                    )
            );

            PdfPCell customerInfo = new PdfPCell();
            customerInfo.setBorder(PdfPCell.NO_BORDER);
            customerInfo.addElement(
                    new Paragraph("Bill To", headingFont)
            );
            customerInfo.addElement(
                    new Paragraph(
                            invoice.getCustomer().getName(),
                            normalFont
                    )
            );
            customerInfo.addElement(
                    new Paragraph(
                            "Customer ID: " +
                                    invoice.getCustomer().getId(),
                            smallFont
                    )
            );

            infoTable.addCell(invoiceInfo);
            infoTable.addCell(customerInfo);

            document.add(infoTable);
            document.add(new Paragraph(" "));

            // Items table
            PdfPTable itemsTable = new PdfPTable(
                    new float[]{1, 3, 2, 1, 2, 2}
            );

            itemsTable.setWidthPercentage(100);
            itemsTable.setSpacingBefore(10);
            itemsTable.setSpacingAfter(15);

            addHeaderCell(itemsTable, "No.");
            addHeaderCell(itemsTable, "Product");
            addHeaderCell(itemsTable, "SKU");
            addHeaderCell(itemsTable, "Qty");
            addHeaderCell(itemsTable, "Unit Price");
            addHeaderCell(itemsTable, "Total");

            int counter = 1;

            for (InvoiceItem item : invoice.getItems()) {

                itemsTable.addCell(
                        new Phrase(String.valueOf(counter++), normalFont)
                );

                itemsTable.addCell(
                        new Phrase(item.getProductName(), normalFont)
                );

                itemsTable.addCell(
                        new Phrase(
                                item.getSku() == null
                                        ? "-"
                                        : item.getSku(),
                                normalFont
                        )
                );

                itemsTable.addCell(
                        new Phrase(
                                String.valueOf(item.getQuantity()),
                                normalFont
                        )
                );

                itemsTable.addCell(
                        new Phrase(
                                formatAmount(item.getUnitPrice()),
                                normalFont
                        )
                );

                itemsTable.addCell(
                        new Phrase(
                                formatAmount(item.getLineTotal()),
                                normalFont
                        )
                );
            }

            document.add(itemsTable);

            // Totals
            PdfPTable totalsTable = new PdfPTable(2);
            totalsTable.setWidthPercentage(45);
            totalsTable.setHorizontalAlignment(Element.ALIGN_RIGHT);

            addTotalRow(
                    totalsTable,
                    "Subtotal",
                    invoice.getSubtotal(),
                    normalFont
            );

            addTotalRow(
                    totalsTable,
                    "Discount",
                    invoice.getDiscount(),
                    normalFont
            );

            addTotalRow(
                    totalsTable,
                    "Tax",
                    invoice.getTax(),
                    normalFont
            );

            addTotalRow(
                    totalsTable,
                    "Grand Total",
                    invoice.getGrandTotal(),
                    headingFont
            );

            addTotalRow(
                    totalsTable,
                    "Paid Amount",
                    invoice.getPaidAmount(),
                    normalFont
            );

            addTotalRow(
                    totalsTable,
                    "Balance Due",
                    invoice.getBalance(),
                    headingFont
            );

            document.add(totalsTable);

            // Payment status
            Paragraph status = new Paragraph(
                    "\nPayment Status: " + invoice.getPaymentStatus(),
                    headingFont
            );

            status.setSpacingBefore(10);
            document.add(status);

            // Payment history
            if (invoice.getPayments() != null
                    && !invoice.getPayments().isEmpty()) {

                Paragraph paymentHeading = new Paragraph(
                        "\nPayment History",
                        headingFont
                );

                document.add(paymentHeading);

                PdfPTable paymentTable = new PdfPTable(
                        new float[]{2, 2, 2, 3}
                );

                paymentTable.setWidthPercentage(100);
                paymentTable.setSpacingBefore(8);

                addHeaderCell(paymentTable, "Date");
                addHeaderCell(paymentTable, "Amount");
                addHeaderCell(paymentTable, "Method");
                addHeaderCell(paymentTable, "Reference");

                for (InvoicePayment payment : invoice.getPayments()) {

                    paymentTable.addCell(
                            new Phrase(
                                    String.valueOf(payment.getPaymentDate()),
                                    smallFont
                            )
                    );

                    paymentTable.addCell(
                            new Phrase(
                                    formatAmount(payment.getAmount()),
                                    smallFont
                            )
                    );

                    paymentTable.addCell(
                            new Phrase(
                                    payment.getPaymentMethod(),
                                    smallFont
                            )
                    );

                    paymentTable.addCell(
                            new Phrase(
                                    payment.getReferenceNumber() == null
                                            ? "-"
                                            : payment.getReferenceNumber(),
                                    smallFont
                            )
                    );
                }

                document.add(paymentTable);
            }

            // Notes
            if (invoice.getNotes() != null
                    && !invoice.getNotes().isBlank()) {

                Paragraph notes = new Paragraph(
                        "\nNotes: " + invoice.getNotes(),
                        normalFont
                );

                notes.setSpacingBefore(12);
                document.add(notes);
            }

            Paragraph footer = new Paragraph(
                    "\nThank you for your business!",
                    smallFont
            );

            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(25);
            document.add(footer);

            document.close();

            return outputStream.toByteArray();

        } catch (Exception exception) {
            throw new RuntimeException(
                    "Failed to generate invoice PDF: "
                            + exception.getMessage(),
                    exception
            );
        }
    }

    private void addHeaderCell(
            PdfPTable table,
            String text
    ) {

        Font font = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD,
                9,
                Color.WHITE
        );

        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new Color(31, 78, 121));
        cell.setPadding(7);

        table.addCell(cell);
    }

    private void addTotalRow(
            PdfPTable table,
            String label,
            BigDecimal amount,
            Font font
    ) {

        PdfPCell labelCell = new PdfPCell(
                new Phrase(label, font)
        );

        PdfPCell amountCell = new PdfPCell(
                new Phrase(formatAmount(amount), font)
        );

        labelCell.setPadding(6);
        amountCell.setPadding(6);
        amountCell.setHorizontalAlignment(Element.ALIGN_RIGHT);

        table.addCell(labelCell);
        table.addCell(amountCell);
    }

    private String formatAmount(BigDecimal amount) {
        return amount == null
                ? "0.00"
                : amount.toPlainString();
    }
}
