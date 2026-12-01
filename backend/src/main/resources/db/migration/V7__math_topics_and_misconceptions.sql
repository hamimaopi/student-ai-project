-- ============================================================================
-- V7__math_topics_and_misconceptions.sql
-- Catalog setup: 10 Math Topics, initial populated misconceptions for
-- Combining Like Terms and Fractions, and link existing scenario.
-- ============================================================================

-- 1. Create Topics Catalog Table
CREATE TABLE IF NOT EXISTS math_topic (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(50) UNIQUE NOT NULL,
    title       VARCHAR(100) NOT NULL,
    description TEXT,
    sort_order  INT NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Create Misconceptions Catalog Table
CREATE TABLE IF NOT EXISTS math_misconception (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    topic_id           UUID NOT NULL REFERENCES math_topic(id) ON DELETE CASCADE,
    code               VARCHAR(100) UNIQUE NOT NULL,
    title              VARCHAR(150) NOT NULL,
    description        TEXT NOT NULL,
    why_it_feels_right TEXT NOT NULL,
    target_concept     TEXT NOT NULL,
    sort_order         INT NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Add Optional Foreign Keys to Scenario (Backward Compatible)
ALTER TABLE scenario ADD COLUMN IF NOT EXISTS topic_id UUID REFERENCES math_topic(id) ON DELETE SET NULL;
ALTER TABLE scenario ADD COLUMN IF NOT EXISTS misconception_id UUID REFERENCES math_misconception(id) ON DELETE SET NULL;

-- 4. Seed 10 Mathematical Topics
INSERT INTO math_topic (id, code, title, description, sort_order)
VALUES 
    (
        '00000000-0000-0000-0001-000000000001',
        'FRACTIONS',
        'Fractions',
        'Understanding fractions, representations, operations, and common denominator reasoning.',
        1
    ),
    (
        '00000000-0000-0000-0001-000000000002',
        'COMBINING_LIKE_TERMS',
        'Combining Like Terms',
        'Simplifying algebraic expressions by identifying and combining like terms.',
        2
    ),
    (
        '00000000-0000-0000-0001-000000000003',
        'ONE_STEP_EQUATIONS',
        'One-Step Equations',
        'Solving single-operation linear equations using inverse operations.',
        3
    ),
    (
        '00000000-0000-0000-0001-000000000004',
        'TWO_STEP_EQUATIONS',
        'Two-Step Equations',
        'Solving linear equations requiring inverse operations in proper sequence.',
        4
    ),
    (
        '00000000-0000-0000-0001-000000000005',
        'DISTRIBUTIVE_PROPERTY',
        'Distributive Property',
        'Applying the distributive property across terms inside parentheses.',
        5
    ),
    (
        '00000000-0000-0000-0001-000000000006',
        'INTEGERS',
        'Integers',
        'Signed number operations, absolute value, and integer rules on a number line.',
        6
    ),
    (
        '00000000-0000-0000-0001-000000000007',
        'RATIOS_PROPORTIONS',
        'Ratios & Proportions',
        'Multiplicative reasoning, unit rates, and proportional relationships.',
        7
    ),
    (
        '00000000-0000-0000-0001-000000000008',
        'PERCENTAGES',
        'Percentages',
        'Calculating percentages, base/part relationships, and percentage change.',
        8
    ),
    (
        '00000000-0000-0000-0001-000000000009',
        'SLOPE_GRAPHING',
        'Slope & Graphing',
        'Rate of change, rise over run, linear relationships, and coordinate graphing.',
        9
    ),
    (
        '00000000-0000-0000-0001-000000000010',
        'EXPONENTS',
        'Exponents',
        'Repeated multiplication, base and power rules, and zero/negative exponent laws.',
        10
    )
ON CONFLICT (id) DO UPDATE SET
    code = EXCLUDED.code,
    title = EXCLUDED.title,
    description = EXCLUDED.description,
    sort_order = EXCLUDED.sort_order;

-- 5. Seed Misconceptions for Topic 1: Fractions
INSERT INTO math_misconception (id, topic_id, code, title, description, why_it_feels_right, target_concept, sort_order)
VALUES 
    (
        '00000000-0000-0000-0002-000000000101',
        '00000000-0000-0000-0001-000000000001',
        'ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY',
        'Adding Numerators and Denominators Separately',
        'Adds fractions by adding numerators together and denominators together across (e.g., 1/2 + 1/3 = 2/5) without finding a common denominator.',
        'Directly applies whole-number addition intuition straight across to both parts of the fraction.',
        'Fractions with unlike denominators must be converted into equivalent fractions with a common denominator before adding numerators, keeping the denominator constant (1/2 + 1/3 = 3/6 + 2/6 = 5/6).',
        1
    ),
    (
        '00000000-0000-0000-0002-000000000102',
        '00000000-0000-0000-0001-000000000001',
        'LARGER_DENOMINATOR_MEANS_LARGER_FRACTION',
        'Larger Denominator Means Larger Fraction',
        'Believes that a larger denominator produces a larger value (e.g., 1/8 > 1/4 because 8 is larger than 4).',
        'Whole-number ordering intuition leads to believing bigger numbers always mean bigger amounts.',
        'The denominator represents the number of equal parts dividing the whole; more parts mean each individual piece is smaller (1/4 > 1/8).',
        2
    ),
    (
        '00000000-0000-0000-0002-000000000103',
        '00000000-0000-0000-0001-000000000001',
        'FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE',
        'Fractions Must Always Be Less Than One Whole',
        'Believes a fraction cannot exceed one whole (treating improper fractions like 5/4 as invalid or equivalent to 4/5).',
        'Fractions are initially introduced as parts of a single whole object (like a pizza slice).',
        'Fractions represent any rational ratio of parts to whole, including values equal to or greater than one (improper fractions and mixed numbers).',
        3
    ),
    (
        '00000000-0000-0000-0002-000000000104',
        '00000000-0000-0000-0001-000000000001',
        'MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER',
        'Multiplying Fractions Always Makes Them Bigger',
        'Expects the product of two fractions to be larger than either factor (e.g., expecting 1/2 * 1/3 to be larger than 1/2).',
        'Whole-number multiplication always results in a larger product (e.g., 2 * 3 = 6).',
        'Multiplying by a positive fraction less than 1 scales the quantity down, finding a part of a part (1/2 * 1/3 = 1/6, which is smaller than 1/2).',
        4
    ),
    (
        '00000000-0000-0000-0002-000000000105',
        '00000000-0000-0000-0001-000000000001',
        'DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION',
        'Denominators Don’t Need to Match for Addition',
        'Adds only the numerators together while keeping one denominator or picking the larger denominator (e.g., 1/2 + 1/4 = 2/4 or 2/2).',
        'Recognizes that denominators stay the same in like-denominator addition, but misapplies that rule to unlike denominators.',
        'You can only add parts that are the same size; denominators must be identical before numerators can be combined.',
        5
    )
ON CONFLICT (id) DO UPDATE SET
    topic_id = EXCLUDED.topic_id,
    code = EXCLUDED.code,
    title = EXCLUDED.title,
    description = EXCLUDED.description,
    why_it_feels_right = EXCLUDED.why_it_feels_right,
    target_concept = EXCLUDED.target_concept,
    sort_order = EXCLUDED.sort_order;

-- 6. Seed Misconceptions for Topic 2: Combining Like Terms
INSERT INTO math_misconception (id, topic_id, code, title, description, why_it_feels_right, target_concept, sort_order)
VALUES 
    (
        '00000000-0000-0000-0002-000000000201',
        '00000000-0000-0000-0001-000000000002',
        'COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE',
        'Combining All Terms Regardless of Variable',
        'Unlike terms in an algebraic expression can and must be combined together into a single simplified term (e.g., believing 3x + 2y = 5xy or adding constants into variable terms).',
        'In arithmetic, math problems always end in a single number answer, so leaving multiple terms separated feels incomplete.',
        'Only like terms (identical variables and exponents) can be combined by adding their coefficients; unlike terms and constants must remain separate.',
        1
    ),
    (
        '00000000-0000-0000-0002-000000000202',
        '00000000-0000-0000-0001-000000000002',
        'LONE_VARIABLE_HAS_NO_COEFFICIENT',
        'Lone Variable Has No Coefficient',
        'Treats a variable without a visible written coefficient (such as x) as having a coefficient of 0 instead of 1 (e.g., 3x + x = 3x or 3).',
        'No written number in front of the variable makes it appear as though the coefficient count is zero.',
        'A lone variable represents exactly one unit of that quantity; its invisible coefficient is 1 (3x + x = 3x + 1x = 4x).',
        2
    ),
    (
        '00000000-0000-0000-0002-000000000203',
        '00000000-0000-0000-0001-000000000002',
        'SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS',
        'Sign Errors When Subtracting Like Terms',
        'Fails to attach the negative sign to the coefficient when combining terms, or misapplies subtraction to subsequent terms (e.g., in 2x - 5x or 4 - 3x + 2x).',
        'Views plus and minus signs only as operations between terms rather than as signs attached to the coefficients.',
        'The sign immediately preceding a term belongs to that term; combining like terms is algebraic addition of signed coefficients.',
        3
    ),
    (
        '00000000-0000-0000-0002-000000000204',
        '00000000-0000-0000-0001-000000000002',
        'ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS',
        'Adding Exponents When Combining Like Terms',
        'Adds the exponents on the variables when adding like terms (e.g., 2x + 3x = 5x^2).',
        'Confuses the multiplication rule for powers (x * x = x^2) with the addition rule for like terms (x + x = 2x).',
        'Combining like terms counts how many units of that term you have; the variable and its exponent remain unchanged (2x + 3x = 5x).',
        4
    )
ON CONFLICT (id) DO UPDATE SET
    topic_id = EXCLUDED.topic_id,
    code = EXCLUDED.code,
    title = EXCLUDED.title,
    description = EXCLUDED.description,
    why_it_feels_right = EXCLUDED.why_it_feels_right,
    target_concept = EXCLUDED.target_concept,
    sort_order = EXCLUDED.sort_order;

-- 7. Link Existing Combining Like Terms Scenario Without Changing Content or ID
UPDATE scenario
SET topic_id = '00000000-0000-0000-0001-000000000002',
    misconception_id = '00000000-0000-0000-0002-000000000201'
WHERE id = '00000000-0000-0000-0000-000000000200';
