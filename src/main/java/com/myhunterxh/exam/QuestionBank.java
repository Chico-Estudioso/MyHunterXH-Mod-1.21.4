package com.myhunterxh.exam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Banco de 50 preguntas de Hunter x Hunter para la Fase 1 del examen. {@code answer}
 * es el indice (0=A, 1=B, 2=C, 3=D) de la opcion correcta.
 */
public final class QuestionBank {

    public record Question(String prompt, String a, String b, String c, String d, int answer) {
        public String option(int i) {
            return switch (i) {
                case 0 -> a;
                case 1 -> b;
                case 2 -> c;
                default -> d;
            };
        }
    }

    private static final List<Question> QUESTIONS = List.of(
            new Question("¿Quién es el presidente de la Asociación de Cazadores en el examen de Gon?", "Netero", "Pariston", "Cheadle", "Ging", 0),
            new Question("¿Qué tipo de Nen es Killua?", "Conjurador", "Potenciador", "Emisor", "Transmutador", 3),
            new Question("¿Cuántas pruebas tuvo el examen que hizo Gon?", "Cuatro", "Tres", "Cinco", "Siete", 2),
            new Question("¿Qué cadena de Kurapika se clava en el corazón y castiga a quien rompe su condición?", "Holy Chain", "Judgment Chain", "Dowsing Chain", "Chain Jail", 1),
            new Question("¿Qué es el Zetsu?", "Concentrar el aura en un punto", "Cerrar toda el aura", "Pasar el aura a un objeto", "Mantener el aura estable", 1),
            new Question("¿Cómo se llama el padre de Gon?", "Ging Freecss", "Isaac Netero", "Silva Zoldyck", "Kite", 0),
            new Question("¿Qué tuvo que pescar Gon para que le dejaran hacer el examen?", "Un tiburón", "Una ballena", "Un Kiriko", "Al Señor del lago", 3),
            new Question("¿Cómo se llama la isla natal de Gon?", "Isla del Tiburón", "Greed Island", "Isla Ballena", "Isla Zevil", 2),
            new Question("¿Qué tipo de Nen es Gon?", "Emisor", "Transmutador", "Potenciador", "Manipulador", 2),
            new Question("¿Cómo se llama el puñetazo que Gon carga como en piedra, papel o tijera?", "Big Bang Impact", "Jajanken", "Ripper Cyclotron", "Palma del Rayo", 1),
            new Question("¿Cómo se llama el hermano mayor de Killua?", "Illumi", "Milluki", "Kalluto", "Alluka", 0),
            new Question("¿A qué familia de asesinos pertenece Killua?", "Nostrade", "Freecss", "Kurta", "Zoldyck", 3),
            new Question("¿Qué había que quitarle a otro aspirante en la isla Zevil?", "Una carta", "Una llave", "Un huevo", "Su placa", 3),
            new Question("¿Quién enseña Nen a Gon y Killua por primera vez?", "Netero", "Biscuit", "Wing", "Kite", 2),
            new Question("¿Quién entrena a Gon y Killua en Greed Island?", "Palm", "Biscuit Krueger", "Melody", "Neon", 1),
            new Question("¿Qué número de examen de Cazador hizo Gon?", "El 287", "El 267", "El 277", "El 297", 0),
            new Question("¿Qué número lleva Chrollo en el Genei Ryodan?", "El 0", "El 1", "El 4", "El 13", 0),
            new Question("¿Cómo se llama el líder del Genei Ryodan?", "Shalnark", "Phinks", "Uvogin", "Chrollo Lucilfer", 3),
            new Question("¿Qué clan exterminó el Genei Ryodan?", "La familia Nostrade", "La familia Zoldyck", "El clan Kurta", "El clan Kakin", 2),
            new Question("¿De qué color se vuelven los ojos de Kurapika cuando se enfada?", "Dorado", "Rojo escarlata", "Azul", "Verde", 1),
            new Question("¿Qué tipo de Nen es Hisoka?", "Potenciador", "Transmutador", "Emisor", "Especialista", 1),
            new Question("¿Cómo se llama el aura elástica de Hisoka?", "Bungee Gum", "Texture Surprise", "Double Face", "Love Machine Gun", 0),
            new Question("¿Qué propiedades tiene la Bungee Gum?", "Las del agua", "Las del acero", "Las del fuego", "Las de la goma y las del chicle", 3),
            new Question("¿Qué es Greed Island?", "Un barco", "Una fruta", "Un juego hecho con Nen", "Una banda de ladrones", 2),
            new Question("¿Qué es el Ren?", "Esconder el aura", "Cerrar el aura", "Sacar mucha más aura de lo normal", "Crear objetos", 2),
            new Question("¿Qué es el Ten?", "Lanzar el aura lejos", "Mantener el aura alrededor del cuerpo", "Anular el aura", "Pasar el aura a un arma", 1),
            new Question("¿Qué es el Hatsu?", "La forma personal de usar tu aura", "Una prueba del examen", "Un arma", "Una ciudad", 0),
            new Question("¿Qué técnica junta el aura en los ojos para ver lo oculto?", "Ko", "In", "En", "Gyo", 3),
            new Question("¿Qué técnica esconde el aura a la vista de los demás?", "Shu", "Gyo", "Ken", "In", 3),
            new Question("¿Qué técnica junta toda el aura en un solo punto del cuerpo?", "En", "Ryu", "Ko", "Ten", 2),
            new Question("¿Qué técnica pasa el aura a un objeto, como un arma?", "In", "Shu", "Gyo", "Zetsu", 1),
            new Question("¿Qué técnica extiende el aura para notar lo que hay alrededor?", "En", "Ko", "Gyo", "Ten", 0),
            new Question("¿Quién dirige la primera prueba del examen de Gon?", "Satotz", "Menchi", "Lippo", "Buhara", 0),
            new Question("¿Qué tipo de Cazadora es Menchi?", "De la lista negra", "De ruinas", "De tesoros", "Gourmet", 3),
            new Question("¿Qué había que cocinar para Menchi en la segunda prueba?", "Sopa", "Pan", "Sushi", "Una tarta", 2),
            new Question("¿A quién llaman «el aplastanovatos»?", "Hanzo", "Tonpa", "Pokkle", "Gittarackur", 1),
            new Question("¿Qué es Hanzo?", "Un cocinero", "Un ninja", "Un médico", "Un pirata", 1),
            new Question("¿Qué quiere ser Leorio?", "Médico", "Rey", "Ladrón", "Examinador", 0),
            new Question("¿Por qué quiere Kurapika ser Cazador?", "Para ver mundo", "Para hacerse rico", "Para encontrar a su padre", "Para vengar a su clan y recuperar sus ojos", 3),
            new Question("¿Para qué familia de la mafia trabaja Kurapika como guardaespaldas?", "Freecss", "Zoldyck", "Nostrade", "Lucilfer", 2),
            new Question("¿Qué tipo de Nen crea objetos de la nada?", "Potenciador", "Emisor", "Conjurador", "Manipulador", 2),
            new Question("¿Qué tipo de Nen es distinto a todos los demás?", "Potenciador", "Especialista", "Transmutador", "Emisor", 1),
            new Question("¿Con qué se descubre el tipo de Nen?", "Con una copa de agua y una hoja", "Con una moneda", "Con un espejo", "Con una vela", 0),
            new Question("Si el agua de la copa rebosa, ¿qué tipo de Nen eres?", "Especialista", "Emisor", "Conjurador", "Potenciador", 3),
            new Question("Si cambia el sabor del agua, ¿qué tipo de Nen eres?", "Emisor", "Potenciador", "Manipulador", "Transmutador", 3),
            new Question("Si cambia el color del agua, ¿qué tipo de Nen eres?", "Conjurador", "Potenciador", "Emisor", "Transmutador", 2),
            new Question("Si aparecen impurezas en el agua, ¿qué tipo de Nen eres?", "Emisor", "Conjurador", "Especialista", "Manipulador", 1),
            new Question("Si la hoja se mueve, ¿qué tipo de Nen eres?", "Manipulador", "Potenciador", "Emisor", "Transmutador", 0),
            new Question("Si pasa cualquier otra cosa en la copa, ¿qué tipo de Nen eres?", "Especialista", "Potenciador", "Conjurador", "Emisor", 0),
            new Question("¿Cómo se llama la técnica de Netero con una estatua gigante?", "Bungee Gum", "Jajanken", "Emperor Time", "Bodhisattva Guanyin de los Cien Tipos", 3)
    );

    private QuestionBank() {}

    public static int size() {
        return QUESTIONS.size();
    }

    public static Question get(int index) {
        return QUESTIONS.get(index);
    }

    /** Selecciona {@code count} preguntas aleatorias sin repeticion. */
    public static List<Question> randomSet(RandomGenerator random, int count) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < QUESTIONS.size(); i++) indices.add(i);
        Collections.shuffle(indices, new java.util.Random(random.nextLong()));
        int n = Math.min(count, indices.size());
        List<Question> result = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            result.add(QUESTIONS.get(indices.get(i)));
        }
        return result;
    }
}
