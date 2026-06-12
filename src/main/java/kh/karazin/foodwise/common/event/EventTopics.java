package kh.karazin.foodwise.common.event;

/**
 * Constants for Kafka topic names — central registry.
 */
public final class EventTopics {

    private EventTopics() {}

    public static final String USER_CREATED = "user.created";
    public static final String ORDER_CREATED = "order.created";
    public static final String ORDER_COMPLETED = "order.completed";
    public static final String ORDER_CANCELLED = "order.cancelled";
    public static final String ORDER_STATUS_CHANGED = "order.status-changed";
    public static final String PAYMENT_COMPLETED = "payment.completed";
    public static final String PAYMENT_FAILED = "payment.failed";
    public static final String SURPRISE_BOX_RESERVED = "surprise-box.reserved";
    public static final String SURPRISE_BOX_STOCK_UPDATED = "surprise-box.stock-updated";
    public static final String RESERVATION_EXPIRED = "reservation.expired";
    public static final String STORE_UPDATED = "store.updated";
    public static final String STORE_FAVORITE_ADDED = "store-favorite.added";
    public static final String STORE_FAVORITE_REMOVED = "store-favorite.removed";
    public static final String MENU_ITEM_UPDATED = "menu-item.updated";
}
