#!/usr/bin/env python3
"""
Script pour remplir la base de données Academix avec des données aléatoires
"""
import sqlite3
import random
from pathlib import Path

# Configuration
DB_PATH = "academix.db"

# Données de test
CLASSES = [
    "Terminale S1",
    "Terminale S2", 
    "Terminale ES",
    "Première S",
    "Première L",
    "Seconde A",
    "Seconde B"
]

SUBJECTS = [
    ("Mathématiques", 4.0),
    ("Physique-Chimie", 3.0),
    ("SVT", 3.0),
    ("Français", 3.0),
    ("Philosophie", 3.0),
    ("Histoire-Géographie", 2.5),
    ("Anglais", 2.0),
    ("Espagnol", 2.0),
    ("EPS", 1.0),
    ("Arts Plastiques", 1.0)
]

FIRST_NAMES = [
    "Mohamed", "Fatima", "Aïcha", "Omar", "Khadija", "Youssef", "Salma",
    "Hassan", "Nadia", "Karim", "Leila", "Amine", "Zineb", "Mehdi", "Sara",
    "Rachid", "Samira", "Hamza", "Malika", "Bilal", "Imane", "Tarik", "Houda",
    "Samir", "Amina", "Khalid", "Latifa", "Mourad", "Jamila", "Aziz"
]

LAST_NAMES = [
    "Alaoui", "Benali", "El Amrani", "Idrissi", "Benjelloun", "Tazi", "Fassi",
    "Berrada", "Chraibi", "Lahlou", "Kettani", "Sefrioui", "Bennani", "Filali",
    "Lazrak", "Mekouar", "Sqalli", "Tounsi", "Zniber", "Guessous"
]

def create_connection():
    """Créer une connexion à la base de données"""
    return sqlite3.connect(DB_PATH)

def clear_database(conn):
    """Vider toutes les tables"""
    cursor = conn.cursor()
    cursor.execute("DELETE FROM grades")
    cursor.execute("DELETE FROM students")
    cursor.execute("DELETE FROM subjects")
    cursor.execute("DELETE FROM classes")
    conn.commit()
    print("✔ Base de données vidée")

def populate_classes(conn):
    """Remplir la table classes"""
    cursor = conn.cursor()
    class_ids = []
    for class_name in CLASSES:
        cursor.execute("INSERT INTO classes (name) VALUES (?)", (class_name,))
        class_ids.append(cursor.lastrowid)
    conn.commit()
    print(f"✔ {len(CLASSES)} classes ajoutées")
    return class_ids

def populate_subjects(conn):
    """Remplir la table subjects"""
    cursor = conn.cursor()
    subject_ids = []
    for name, coeff in SUBJECTS:
        cursor.execute("INSERT INTO subjects (name, coefficient) VALUES (?, ?)", (name, coeff))
        subject_ids.append(cursor.lastrowid)
    conn.commit()
    print(f"✔ {len(SUBJECTS)} matières ajoutées")
    return subject_ids

def populate_students(conn, class_ids, num_students=50):
    """Remplir la table students"""
    cursor = conn.cursor()
    student_ids = []
    
    for _ in range(num_students):
        first_name = random.choice(FIRST_NAMES)
        last_name = random.choice(LAST_NAMES)
        class_id = random.choice(class_ids)
        
        cursor.execute(
            "INSERT INTO students (first_name, last_name, class_id) VALUES (?, ?, ?)",
            (first_name, last_name, class_id)
        )
        student_ids.append(cursor.lastrowid)
    
    conn.commit()
    print(f"✔ {num_students} étudiants ajoutés")
    return student_ids

def populate_grades(conn, student_ids, subject_ids):
    """Remplir la table grades avec notes sur 100"""
    cursor = conn.cursor()
    total_grades = 0
    
    for student_id in student_ids:
        # Chaque étudiant a des notes pour 60-100% des matières
        num_subjects = random.randint(int(len(subject_ids) * 0.6), len(subject_ids))
        selected_subjects = random.sample(subject_ids, num_subjects)
        
        for subject_id in selected_subjects:
            # Distribution réaliste des notes sur 100
            # 70% des notes entre 70 et 85 (B-/B/B+)
            # 20% des notes entre 85 et 95 (A-/A)
            # 10% des notes entre 50 et 70 (D/C)
            rand = random.random()
            if rand < 0.7:
                score = random.uniform(70, 85)
            elif rand < 0.9:
                score = random.uniform(85, 95)
            else:
                score = random.uniform(50, 70)
            
            score = round(score, 2)
            
            cursor.execute(
                "INSERT INTO grades (student_id, subject_id, score) VALUES (?, ?, ?)",
                (student_id, subject_id, score)
            )
            total_grades += 1
    
    conn.commit()
    print(f"✔ {total_grades} notes ajoutées (échelle 0-100)")

def main():
    print("\n🎓 Remplissage de la base de données Academix\n")
    print("=" * 50)
    
    # Vérifier si la DB existe
    if not Path(DB_PATH).exists():
        print(f"❌ Erreur: {DB_PATH} n'existe pas!")
        print("Lance d'abord l'application Kotlin pour créer la base.")
        return
    
    conn = create_connection()
    
    try:
        # Activer les foreign keys
        conn.execute("PRAGMA foreign_keys = ON")
        
        # Vider la base
        clear_database(conn)
        
        # Remplir les tables
        class_ids = populate_classes(conn)
        subject_ids = populate_subjects(conn)
        student_ids = populate_students(conn, class_ids, num_students=50)
        populate_grades(conn, student_ids, subject_ids)
        
        print("=" * 50)
        print("\n✅ Base de données remplie avec succès!\n")
        print(f"📊 Résumé:")
        print(f"   • {len(class_ids)} classes")
        print(f"   • {len(subject_ids)} matières")
        print(f"   • {len(student_ids)} étudiants")
        print(f"   • ~{len(student_ids) * len(subject_ids) * 0.8:.0f} notes\n")
        
    except Exception as e:
        print(f"\n❌ Erreur: {e}")
        conn.rollback()
    finally:
        conn.close()

if __name__ == "__main__":
    main()
