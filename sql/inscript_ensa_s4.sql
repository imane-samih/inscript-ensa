-- Inscript'ENSA, TP 3 : la base complète (modules, étudiants, inscriptions).
-- Remplace la base du TP 2. À exécuter dans phpMyAdmin (onglet SQL) ou en ligne de commande, en root :
--   C:\xampp\mysql\bin\mysql.exe -u root < sql/inscript_ensa_s4.sql

SET NAMES utf8mb4;

DROP DATABASE IF EXISTS inscript_ensa;
CREATE DATABASE inscript_ensa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE inscript_ensa;

-- Les modules, avec une colonne version pour le verrouillage optimiste (@Version)
CREATE TABLE module (
    code      VARCHAR(10)  NOT NULL PRIMARY KEY,
    intitule  VARCHAR(100) NOT NULL,
    filiere   VARCHAR(10)  NOT NULL,
    semestre  INT          NOT NULL,
    places    INT          NOT NULL,
    version   INT          NOT NULL DEFAULT 0
);

-- Les étudiants : une clé technique choisie par MySQL, le CNE unique
CREATE TABLE etudiant (
    id       BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    cne      VARCHAR(10)  NOT NULL UNIQUE,
    nom      VARCHAR(50)  NOT NULL,
    prenom   VARCHAR(50)  NOT NULL,
    filiere  VARCHAR(10)  NOT NULL
);

-- Les inscriptions : un étudiant, un module, une date ; jamais deux fois le même couple (R2)
CREATE TABLE inscription (
    id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    etudiant_id       BIGINT       NOT NULL,
    module_code       VARCHAR(10)  NOT NULL,
    date_inscription  DATE         NOT NULL,
    CONSTRAINT fk_inscription_etudiant FOREIGN KEY (etudiant_id) REFERENCES etudiant (id),
    CONSTRAINT fk_inscription_module   FOREIGN KEY (module_code) REFERENCES module (code),
    CONSTRAINT uq_inscription UNIQUE (etudiant_id, module_code)
);

INSERT INTO module (code, intitule, filiere, semestre, places) VALUES
    ('M231', 'Technologie Jakarta EE et frameworks avancés', 'GI', 3, 40),
    ('M232', 'Bases de données avancées et NoSQL',           'GI', 3, 35),
    ('M233', 'Réseaux et sécurité',                          'GI', 3, 0),
    ('M241', 'Intelligence artificielle',                    'GI', 4, 30),
    ('M311', 'Mécanique des fluides',                        'GM', 3, 25),
    ('M312', 'Conception assistée par ordinateur',           'GM', 3, 20);

INSERT INTO etudiant (cne, nom, prenom, filiere) VALUES
    ('D130000101', 'Alaoui',     'Salma',   'GI'),
    ('D130000102', 'Bennani',    'Ahmed',   'GM'),
    ('D130000103', 'El Idrissi', 'Youssef', 'GI'),
    ('D130000104', 'Tazi',       'Hajar',   'GI');

-- Trois inscriptions de départ : Youssef en M231 et M232, Hajar en M233
INSERT INTO inscription (etudiant_id, module_code, date_inscription) VALUES
    ((SELECT id FROM etudiant WHERE cne = 'D130000103'), 'M231', '2026-09-15'),
    ((SELECT id FROM etudiant WHERE cne = 'D130000103'), 'M232', '2026-09-15'),
    ((SELECT id FROM etudiant WHERE cne = 'D130000104'), 'M233', '2026-09-16');

-- L'utilisateur de l'application : lire et écrire, rien d'autre
CREATE USER IF NOT EXISTS 'inscript'@'localhost' IDENTIFIED BY 'inscript2026';
GRANT SELECT, INSERT, UPDATE, DELETE ON inscript_ensa.* TO 'inscript'@'localhost';
FLUSH PRIVILEGES;
