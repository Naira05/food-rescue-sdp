package TemplateDP.Report;

import AdapterDP.Payment;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public class PaymentReport extends ReportGenerator {
    private final Supplier<List<Payment>> source;
    private List<Payment> payments;

    public PaymentReport(Supplier<List<Payment>> source) {
        super("Payment Report");
        this.source = Objects.requireNonNull(source);
    }

    @Override
    protected void fetchData() {
        payments = new ArrayList<>(source.get());
    }

    @Override
    protected void buildBody() {
        appendLine("Total payment records: " + payments.size());

        for (Payment payment : payments) {
            appendLine("Payment ID: " + payment.getPaymentId()
                    + ", amount: " + payment.getAmount()
                    + ", method: " + payment.getMethod()
                    + ", status: " + payment.getStatus());
        }
    }
}
