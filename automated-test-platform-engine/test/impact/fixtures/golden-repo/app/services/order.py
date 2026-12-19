from app.models.order import Order


def build_order(order_id):
    return Order(order_id)
