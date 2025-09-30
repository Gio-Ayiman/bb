package pro.bakoai.apipvittransaction.consts;

public interface Message {
    String PAYMENT_PENDING = "Votre demande de paiement %s a été initiée avec succès et est en cours de traitement. Veuillez patienter le statut définitif de votre transaction";
    String PAYMENT_FAILED = "Votre demande de paiement %s a échoué";
    String GIVE_CHANGE_PENDING = "Votre rendue monnaie %s a été initiée avec succès et est en cours de traitement. Veuillez patienter le statut définitif de votre transaction";
    String GIVE_CHANGE_PAYMENT_SUCCESSFUL = "Votre transaction %s a été effectué avec succès";
    String GIVE_CHANGE_FAILED = "Votre transaction %s a échoué";
    String SMS_PAYMENT = "Paiement de %s F MARCHAND pour ref %s de %s a ete effectue avec succes. Cout: %s FCFA. Solde %s F. TID: XXXXXXXXXXXXXXXXX.";
    String SMS_GIVE_CHANGE = "Vous avez envoye %s FCFA au %s, PVit Test. Nouveau solde: %s FCFA.TID: XXXXXXXXXX";

    String SMS_GIVE_CHANGE_AMBIGUOUS = "Votre transction %s a un statut AMBIGUE. Merci d'effectuer un raffraichissement de statut";
}
