-- Local dev database: creates all tables (same as src/main/resources/schema.sql) then adds fake data.
-- Run in DBeaver (Execute SQL Script, Alt+X) or:
--   docker compose exec -T db psql -U kitchen -d kitchen < kitchen_backend/dev-seed.sql
-- Safe to run more than once.

-- ===== Schema =====
CREATE TABLE IF NOT EXISTS customers
(
    id        INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    firstname VARCHAR(255) NOT NULL,
    email     VARCHAR(255) NOT NULL UNIQUE,
    password  VARCHAR(255) NOT NULL,
    role      VARCHAR(20)  NOT NULL DEFAULT 'USER'
);

ALTER TABLE customers
    ADD COLUMN IF NOT EXISTS role VARCHAR(20) NOT NULL DEFAULT 'USER';

CREATE TABLE IF NOT EXISTS recipes
(
    id                     INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    spoonacular_id         INT,
    title                  VARCHAR(255) NOT NULL,
    image                  VARCHAR(512) NOT NULL,
    summary                TEXT,
    instructions           TEXT,
    ingredients_json       TEXT,
    instruction_steps_json TEXT,
    prep_minutes           INT,
    cook_minutes           INT,
    ready_minutes          INT,
    calories               INT,
    diet                   VARCHAR(255), -- e.g. "vegan,gluten free"
    category               VARCHAR(50),
    description            TEXT,
    created_at             TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    creator                VARCHAR(255) NOT NULL
);

ALTER TABLE recipes
    ADD COLUMN IF NOT EXISTS ingredients_json TEXT;

ALTER TABLE recipes
    ADD COLUMN IF NOT EXISTS instruction_steps_json TEXT;

ALTER TABLE recipes
    ADD COLUMN IF NOT EXISTS category VARCHAR(50);

ALTER TABLE recipes
    ADD COLUMN IF NOT EXISTS description TEXT;

ALTER TABLE recipes
    ALTER COLUMN spoonacular_id DROP NOT NULL;

ALTER TABLE recipes
    DROP CONSTRAINT IF EXISTS recipes_spoonacular_id_key;



CREATE TABLE IF NOT EXISTS customer_saved_recipes
(
    customer_id INT NOT NULL,
    recipe_id   INT NOT NULL,
    saved_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    description VARCHAR(1000),

    PRIMARY KEY (customer_id, recipe_id),

    FOREIGN KEY (customer_id)
        REFERENCES customers (id)
        ON DELETE CASCADE,

    FOREIGN KEY (recipe_id)
        REFERENCES recipes (id)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS inventory
(
    item_id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customerid INTEGER NOT NULL,
    item        TEXT    NOT NULL,
    description TEXT,
    image       TEXT,
    quantity    INTEGER NOT NULL
);


CREATE TABLE IF NOT EXISTS items
(
    id   BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    name VARCHAR(255) NOT NULL,
    UNIQUE (name)
);





-- ===== Fake data =====
-- Logins:
--   Admin: admin@kitchen.local / Admin123!
--   User:  user@kitchen.local  / User123!

INSERT INTO customers (firstname, email, password, role) VALUES
  ('Admin', 'admin@kitchen.local', '$2a$10$h.HA.KKyi4EMapeoXnuy4OUDbQLvHfuAr3qcZSN/xz4x6qpjD/lIi', 'ADMIN'),
  ('Sam',   'user@kitchen.local',  '$2a$10$kc7TFbOZZyWNFGbBMLgE5.ARh69Lh1xLnN1E9ZFn1fUmdDWEAV22.', 'USER')
ON CONFLICT (email) DO NOTHING;

INSERT INTO recipes (title, image, summary, description, instructions, ingredients_json, instruction_steps_json,
                     prep_minutes, cook_minutes, ready_minutes, calories, diet, category, creator)
SELECT * FROM (VALUES
  ('Classic Pancakes', '/uploads/seed-burger.jpg',
   'Fluffy weekend pancakes.', 'Fluffy weekend pancakes.',
   'Whisk dry ingredients, add wet, cook on a hot pan.',
   '["1 1/2 cups flour","3 1/2 tsp baking powder","1 tbsp sugar","1 1/4 cups milk","1 egg","3 tbsp melted butter"]',
   '["Whisk the flour, baking powder and sugar in a bowl.","Add the milk, egg and butter and mix until just smooth.","Pour 1/4 cup batter onto a hot greased pan and cook until bubbles form, then flip."]',
   5, 15, 20, 350, 'vegetarian', 'Breakfast', 'Admin'),
  ('Spaghetti Bolognese', '/uploads/seed-burger.jpg',
   'A simple beef and tomato pasta.', 'A simple beef and tomato pasta.',
   'Brown the mince, simmer with tomatoes, serve over spaghetti.',
   '["400g spaghetti","500g beef mince","1 onion, diced","2 cloves garlic","400g tin chopped tomatoes","2 tbsp tomato paste"]',
   '["Cook the spaghetti in salted boiling water.","Fry the onion and garlic, then brown the mince.","Stir in the tomatoes and paste and simmer for 20 minutes.","Serve the sauce over the spaghetti."]',
   10, 30, 40, 620, NULL, 'Dinner', 'Admin'),
  ('Greek Salad', '/uploads/seed-burger.jpg',
   'Fresh salad with feta and olives.', 'Fresh salad with feta and olives.',
   'Chop the vegetables, add feta and olives, dress with oil.',
   '["2 tomatoes","1 cucumber","1/2 red onion","100g feta","1/4 cup olives","2 tbsp olive oil"]',
   '["Chop the tomatoes, cucumber and onion.","Add the feta and olives.","Drizzle with olive oil and season to taste."]',
   10, 0, 10, 280, 'vegetarian,gluten free', 'Lunch', 'Sam')
) AS v(title, image, summary, description, instructions, ingredients_json, instruction_steps_json,
       prep_minutes, cook_minutes, ready_minutes, calories, diet, category, creator)
WHERE NOT EXISTS (SELECT 1 FROM recipes r WHERE r.title = v.title);
