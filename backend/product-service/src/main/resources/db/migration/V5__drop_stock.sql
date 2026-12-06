-- Lesson 11: stock now belongs to inventory-service (its own inventory_db).
-- product-service must not keep a second copy: two copies of the same number WILL disagree one day.
DROP TABLE stock;