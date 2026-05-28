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
            new Question("¿Quien es el presidente de la Asociacion de Cazadores durante el examen de Gon?", "Netero", "Pariston", "Cheadle", "Ging", 0),
            new Question("¿Que tipo de Nen usa Killua?", "Enhancer", "Transmuter", "Emitter", "Conjurer", 1),
            new Question("¿Cuantas fases tiene el examen de Cazador en el anime?", "3", "4", "5", "6", 2),
            new Question("¿Como se llama la tecnica de Kurapika que atrapa a un objetivo?", "Emperor Time", "Steal Chain", "Judgment Chain", "Holy Chain", 2),
            new Question("¿Que es el Zetsu?", "Concentrar aura en un punto", "Suprimir toda el aura", "Extender aura a objetos", "Mantener aura estable", 1),
            new Question("¿Cual es el nombre completo del padre de Gon?", "Ging Freecss", "Isaac Netero", "Silva Zoldyck", "Kite", 0),
            new Question("¿Que animal busca Gon que su padre supuestamente vio?", "Kiriko", "Maestro del lago", "Foxbear", "Camaleon gigante", 1),
            new Question("¿Como se llama la isla natal de Gon?", "Isla Ballena", "Isla Greed", "Isla del Tiburon", "Isla York", 0),
            new Question("¿Que tipo de Nen es Gon?", "Enhancer", "Transmuter", "Emitter", "Manipulator", 0),
            new Question("¿Cual es la tecnica definitiva de Gon contra Pitou?", "Jajanken", "Big Bang Impact", "Rock", "First Comes Rock", 1),
            new Question("¿Como se llama el hermano mayor de Killua?", "Illumi", "Milluki", "Kalluto", "Alluka", 0),
            new Question("¿A que familia de asesinos pertenece Killua?", "Zoldyck", "Freecss", "Kurta", "Nostrade", 0),
            new Question("¿Que objeto debe robar Killua en la tercera fase para Gon?", "Una placa", "Un huevo", "Una llave", "Una insignia", 0),
            new Question("¿Quien entrena a Gon y Killua en Nen por primera vez?", "Wing", "Bisky", "Netero", "Kite", 0),
            new Question("¿Como se llama la maestra que entrena a Gon y Killua en Greed Island?", "Biscuit Krueger", "Palm", "Melody", "Neon", 0),
            new Question("¿Cual es el numero del examen de Cazador en el que participa Gon?", "287", "288", "289", "290", 2),
            new Question("¿Que arana del Genei Ryodan tiene el numero 0?", "Chrollo", "Hisoka", "Nobunaga", "Feitan", 0),
            new Question("¿Como se llama el lider del Genei Ryodan?", "Chrollo Lucilfer", "Phinks", "Uvogin", "Shalnark", 0),
            new Question("¿Que clan masacro el Genei Ryodan?", "Clan Kurta", "Familia Zoldyck", "Clan Hui Guo Rou", "Tribu Kakin", 0),
            new Question("¿De que color se vuelven los ojos de Kurapika cuando se enfada?", "Rojo escarlata", "Dorado", "Azul", "Verde", 0),
            new Question("¿Cual es el tipo de Nen de Hisoka?", "Transmuter", "Enhancer", "Emitter", "Specialist", 0),
            new Question("¿Como se llama el chicle de Nen de Hisoka?", "Bungee Gum", "Texture Surprise", "Elastic Love", "Gum Field", 0),
            new Question("¿Que propiedades tiene el Bungee Gum?", "Las del chicle y el caucho", "Las del acero", "Las del fuego", "Las del agua", 0),
            new Question("¿Como se llama la fruta tematica de Greed Island?", "No es una fruta, es un juego", "Manzana dorada", "Baya de Nen", "Fruta del cazador", 0),
            new Question("¿Que es el Ren?", "Suprimir el aura", "Emitir un aura intensa y abundante", "Esconder el aura", "Materializar objetos", 1),
            new Question("¿Que es el Ten?", "Mantener el aura alrededor del cuerpo", "Disparar aura", "Anular el aura", "Crear contratos", 0),
            new Question("¿Que es el Hatsu?", "La proyeccion personal del propio aura", "Una fase del examen", "Un tipo de mob", "Una ciudad", 0),
            new Question("¿Como se llama la tecnica de percepcion que permite ver el aura?", "Gyo", "In", "En", "Ko", 0),
            new Question("¿Que tecnica oculta el aura de un objeto?", "In", "Gyo", "Ken", "Shu", 0),
            new Question("¿Que tecnica concentra el aura en un solo punto del cuerpo?", "Ko", "Ryu", "En", "Ten", 0),
            new Question("¿Que tecnica extiende el aura a un objeto como un arma?", "Shu", "In", "Gyo", "Zetsu", 0),
            new Question("¿Que tecnica crea un campo esferico de percepcion de aura?", "En", "Ko", "Gyo", "Ten", 0),
            new Question("¿Quien es el examinador de la primera fase del examen de Gon?", "Satotz", "Menchi", "Lippo", "Buhara", 0),
            new Question("¿Que profesion tienen los examinadores de la segunda fase (cocina)?", "Cazadores Gourmet", "Cazadores de Bestias", "Cazadores de Ruinas", "Cazadores de Tesoros", 0),
            new Question("¿Como se llama el guia ciego del barco que evalua a Kurapika y Leorio?", "No tiene nombre conocido", "Tonpa", "Satotz", "Bean", 0),
            new Question("¿Quien es conocido como 'el novato asesino' por reprobar 35 veces?", "Tonpa", "Hanzo", "Pokkle", "Gittarackur", 0),
            new Question("¿De que pais viene el ninja Hanzo?", "Jappon", "Kakin", "Padokea", "Begerossee", 0),
            new Question("¿Cual es el sueno de Leorio?", "Ser medico", "Ser rico", "Encontrar a su familia", "Vengarse", 0),
            new Question("¿Por que Kurapika quiere ser Cazador?", "Vengar a su clan y recuperar sus ojos", "Hacerse rico", "Encontrar a su padre", "Explorar el mundo", 0),
            new Question("¿Como se llama el guardaespaldas jefe de la familia Nostrade que es Kurapika?", "Lider del equipo de seguridad", "Mayordomo", "Chofer", "Cocinero", 0),
            new Question("¿Que tipo de Nen permite materializar objetos de la nada?", "Conjurer (Materializacion)", "Emitter", "Enhancer", "Manipulator", 0),
            new Question("¿Que tipo de Nen es el mas raro segun el hexagono?", "Specialist", "Enhancer", "Transmuter", "Emitter", 0),
            new Question("¿Como se llama el agua usada para revelar el tipo de Nen con una hoja y una copa?", "Agua de la adivinacion del aura", "Agua bendita", "Agua de Nen", "Rocio sagrado", 0),
            new Question("Si el agua rebosa al poner la hoja, ¿que tipo de Nen eres?", "Enhancer", "Emitter", "Conjurer", "Specialist", 0),
            new Question("Si cambia el sabor del agua, ¿que tipo de Nen eres?", "Transmuter", "Enhancer", "Manipulator", "Emitter", 0),
            new Question("Si el color del agua cambia, ¿que tipo de Nen eres?", "Emitter", "Enhancer", "Conjurer", "Transmuter", 0),
            new Question("Si aparece un objeto en el agua, ¿que tipo de Nen eres?", "Conjurer", "Emitter", "Specialist", "Manipulator", 0),
            new Question("Si las hojas se mueven, ¿que tipo de Nen eres?", "Manipulator", "Enhancer", "Emitter", "Transmuter", 0),
            new Question("Si ocurre algo distinto a lo anterior, ¿que tipo de Nen eres?", "Specialist", "Enhancer", "Conjurer", "Emitter", 0),
            new Question("¿Como se llama la tecnica suprema de Netero?", "Cien Tipos de Mano de Guanyin", "Jajanken", "Emperor Time", "Bungee Gum", 0)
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
