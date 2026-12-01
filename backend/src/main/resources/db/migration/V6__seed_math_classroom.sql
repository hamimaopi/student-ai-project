-- ============================================================================
-- V6__seed_math_classroom.sql
-- Seed Math Classroom, Algebra Quiz Review Scenario (Combining Like Terms),
-- Math Students (Matty, Melinda, Toby), and Shared Misconception Mental Models
-- ============================================================================

-- 1. Seed Math Classroom
INSERT INTO classroom (id, subject, name, description)
VALUES (
    '00000000-0000-0000-0000-000000000002',
    'MATH',
    '8th Grade Pre-Algebra: Expressions & Equations',
    'Middle school pre-algebra classroom focused on simplifying algebraic expressions and combining like terms.'
)
ON CONFLICT (id) DO UPDATE SET
    subject = EXCLUDED.subject,
    name = EXCLUDED.name,
    description = EXCLUDED.description;

-- 2. Seed Math Students (Matty, Melinda, Toby)
-- Note: Classroom-wide constraints like response length limits and general behavioral rules
-- are managed by the simulation engine, keeping individual profiles focused on personality.
INSERT INTO student (id, name, personality, grade_level, avatar_url, participation_weight, speaking_style)
VALUES 
    (
        '00000000-0000-0000-0000-000000000040',
        'Matty',
        'Assertive, expressive, and intellectually curious. Loves discovering shortcuts and patterns, and enjoys explaining and defending his algebraic reasoning to the class. Highly confident and can be stubborn when challenged, but genuinely wants to understand mathematics deeply.',
        '8th Grade',
        '/images/avatar_matty.svg',
        40,
        'Confident, articulate, direct, and conversational. Boldly shares ideas and defends his logic with conviction.'
    ),
    (
        '00000000-0000-0000-0000-000000000050',
        'Melinda',
        'Observant, reflective, and analytical. Thinks carefully about why mathematical rules work before answering. Sometimes doubts her answers and seeks confirmation from the teacher, but notices contradictions in explanations and can speak with quiet confidence when a concept truly makes sense to her.',
        '8th Grade',
        '/images/avatar_melinda.svg',
        30,
        'Thoughtful, polite, questioning, and precise. Often asks clarifying questions and checks for confirmation.'
    ),
    (
        '00000000-0000-0000-0000-000000000060',
        'Toby',
        'Friendly, approachable, and practical. A hands-on visual thinker who understands mathematics best through concrete examples, physical objects, grouping boxes, and drawing out expressions. Less interested in abstract symbols; asks straightforward questions and figures things out by testing how things work.',
        '8th Grade',
        '/images/avatar_toby.svg',
        30,
        'Casual, visual, concrete, and cooperative. Uses visual and physical analogies like "piles", "boxes", and "pieces".'
    )
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    personality = EXCLUDED.personality,
    grade_level = EXCLUDED.grade_level,
    avatar_url = EXCLUDED.avatar_url,
    participation_weight = EXCLUDED.participation_weight,
    speaking_style = EXCLUDED.speaking_style;

-- 3. Enroll Matty, Melinda, and Toby into the Math Classroom
INSERT INTO classroom_student (classroom_id, student_id)
VALUES 
    ('00000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000040'), -- Matty
    ('00000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000050'), -- Melinda
    ('00000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000060')  -- Toby
ON CONFLICT (classroom_id, student_id) DO NOTHING;

-- 4. Seed Algebra Quiz Review Scenario (Combining Like Terms)
INSERT INTO scenario (id, classroom_id, title, description, is_ai_generated)
VALUES (
    '00000000-0000-0000-0000-000000000200',
    '00000000-0000-0000-0000-000000000002',
    'Algebra Quiz Review: Combining Like Terms',
    'Yesterday, the class completed a short algebra quiz on simplifying expressions. On Question 4, students were asked to simplify: 3x + 2y + 5x + 4. All three students made the same underlying conceptual error—combining unlike terms—though each arrived at a different incorrect answer! Matty combined the unlike variable terms to get 10xy + 4. Melinda combined the standalone constant with the y term to get 8x + 6y. Toby grouped all variables and numbers into one total pile to get 14xy. The teacher is now returning the quizzes to discuss what like terms really are and when an algebraic expression is in simplest form.',
    false
)
ON CONFLICT (id) DO UPDATE SET
    classroom_id = EXCLUDED.classroom_id,
    title = EXCLUDED.title,
    description = EXCLUDED.description,
    is_ai_generated = EXCLUDED.is_ai_generated;

-- 5. Seed Matty's Mental Model (Shared Misconception, Confident Problem-Solver Persona)
INSERT INTO student_mental_model (id, scenario_id, student_id, wrong_belief, why_it_feels_right, defenses, initial_state, target_concept)
VALUES (
    '00000000-0000-0000-0000-000000002400',
    '00000000-0000-0000-0000-000000000200',
    '00000000-0000-0000-0000-000000000040',
    'Unlike terms in an algebraic expression can and must be combined together into a single simplified term. In expressions like 3x + 2y + 5x + 4, terms with different variables or standalone constants must be merged because an algebraic expression is not considered finished or simplified until everything is combined.',
    'In arithmetic, math problems always end with a single number answer, so leaving multiple terms separated feels incomplete.',
    '["In algebra, an answer isn''t simplified if you leave x and y separate—three x plus two y gives five xy!", "Why would we leave terms separate if we can add the numbers together?", "If we are simplifying, shouldn''t all variable parts combine into one final term?"]'::jsonb,
    'CONFIDENTLY_WRONG',
    'Only like terms (terms with the exact same variables and exponents) can be combined by adding their coefficients. Unlike terms and constants cannot be combined and must remain separate (in 3x + 2y + 5x + 4, only 3x and 5x combine, giving 8x + 2y + 4 as the simplest form).'
)
ON CONFLICT (scenario_id, student_id) DO UPDATE SET
    wrong_belief = EXCLUDED.wrong_belief,
    why_it_feels_right = EXCLUDED.why_it_feels_right,
    defenses = EXCLUDED.defenses,
    initial_state = EXCLUDED.initial_state,
    target_concept = EXCLUDED.target_concept;

-- 6. Seed Melinda's Mental Model (Shared Misconception, Thoughtful Analyst Persona)
INSERT INTO student_mental_model (id, scenario_id, student_id, wrong_belief, why_it_feels_right, defenses, initial_state, target_concept)
VALUES (
    '00000000-0000-0000-0000-000000002500',
    '00000000-0000-0000-0000-000000000200',
    '00000000-0000-0000-0000-000000000050',
    'Unlike terms in an algebraic expression can and must be combined together into a single simplified term. In expressions like 3x + 2y + 5x + 4, terms with different variables or standalone constants must be merged because an algebraic expression is not considered finished or simplified until everything is combined.',
    'In arithmetic, math problems always end with a single number answer, so leaving multiple terms separated feels incomplete.',
    '["I combined 3x and 5x to get 8x, but then with 2y and 4 left over, I added them to get 6y.", "Can 2y and 4 really stay separate if we''re supposed to simplify as much as possible?", "I wasn''t sure if 4 without a variable could combine with 2y into 6y, but it felt unfinished otherwise."]'::jsonb,
    'CONFIDENTLY_WRONG',
    'Only like terms (terms with the exact same variables and exponents) can be combined by adding their coefficients. Unlike terms and constants cannot be combined and must remain separate (in 3x + 2y + 5x + 4, only 3x and 5x combine, giving 8x + 2y + 4 as the simplest form).'
)
ON CONFLICT (scenario_id, student_id) DO UPDATE SET
    wrong_belief = EXCLUDED.wrong_belief,
    why_it_feels_right = EXCLUDED.why_it_feels_right,
    defenses = EXCLUDED.defenses,
    initial_state = EXCLUDED.initial_state,
    target_concept = EXCLUDED.target_concept;

-- 7. Seed Toby's Mental Model (Shared Misconception, Hands-On Visual Thinker Persona)
INSERT INTO student_mental_model (id, scenario_id, student_id, wrong_belief, why_it_feels_right, defenses, initial_state, target_concept)
VALUES (
    '00000000-0000-0000-0000-000000002600',
    '00000000-0000-0000-0000-000000000200',
    '00000000-0000-0000-0000-000000000060',
    'Unlike terms in an algebraic expression can and must be combined together into a single simplified term. In expressions like 3x + 2y + 5x + 4, terms with different variables or standalone constants must be merged because an algebraic expression is not considered finished or simplified until everything is combined.',
    'In arithmetic, math problems always end with a single number answer, so leaving multiple terms separated feels incomplete.',
    '["I drew out all the terms in boxes and put them into one pile, so doesn''t it make 14xy?", "When you have 3 of these, 2 of those, and 4 more, don''t we just count up all of them together?", "Can''t we just add the numbers together to make one big group?"]'::jsonb,
    'CONFIDENTLY_WRONG',
    'Only like terms (terms with the exact same variables and exponents) can be combined by adding their coefficients. Unlike terms and constants cannot be combined and must remain separate (in 3x + 2y + 5x + 4, only 3x and 5x combine, giving 8x + 2y + 4 as the simplest form).'
)
ON CONFLICT (scenario_id, student_id) DO UPDATE SET
    wrong_belief = EXCLUDED.wrong_belief,
    why_it_feels_right = EXCLUDED.why_it_feels_right,
    defenses = EXCLUDED.defenses,
    initial_state = EXCLUDED.initial_state,
    target_concept = EXCLUDED.target_concept;
