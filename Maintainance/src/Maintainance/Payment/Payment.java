package Maintainance.Payment;

import java.math.BigDecimal;

/** One bill: one room, one month. Paid bills stay in the table as history. */
public class Payment {
    private final String uid, month, status, date, uk, paidVia, txnRef;
    private final int year;
    private final BigDecimal amount;

    public Payment(String uk, String uid, String month, String status, String date,
                   BigDecimal amount, int year, String paidVia, String txnRef) {
        this.uk = uk;
        this.uid = uid;
        this.month = month;
        this.status = status;
        this.date = date;
        this.amount = amount;
        this.year = year;
        this.paidVia = paidVia;
        this.txnRef = txnRef;
    }

    /** The same text is built by SQL in ClientDashboard: key|wing|room (separators avoid look-alike clashes). */
    public static String makeUid(String uniqueKey, String wing, String roomNo) {
        return uniqueKey + "|" + wing + "|" + roomNo;
    }

    public String getUid() { return uid; }
    public String getMonth() { return month; }
    public String getStatus() { return status; }
    public String getDate() { return date; }
    public BigDecimal getAmount() { return amount; }
    public int getYear() { return year; }
    public String getUk() { return uk; }
    public String getPaidVia() { return paidVia; }
    public String getTxnRef() { return txnRef; }
    public boolean isPaid() { return "paid".equals(status); }
}
