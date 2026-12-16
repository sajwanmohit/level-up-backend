UPDATE nutrition_log SET fibre = 0 WHERE fibre IS NULL;

ALTER TABLE nutrition_log
    ALTER COLUMN fibre SET NOT NULL;
