package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;

import java.util.TreeSet;

import org.junit.Test;

import br.com.wdc.petshop.api.PetshopApi;
import br.com.wdc.petshop.i18n.PetshopMessages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;

/** Every failure an action declares has its text in every language of the catalog: a screen never shows a key. */
public class ApiErrorTextsTest {

    @Test
    public void everyDeclaredError_isWorded_inEveryLanguage() {
        var missing = new TreeSet<String>();
        for (var contract : PetshopApi.ALL) {
            for (var error : contract.errors()) {
                var key = ApiErrorMessages.keyOf(error);
                for (var language : PetshopMessages.LANGUAGES) {
                    if (key.equals(PetshopMessages.text(language, key))) {
                        missing.add(language + " " + key);
                    }
                }
            }
        }
        assertEquals("the errors without a text", new TreeSet<String>(), missing);
    }
}
