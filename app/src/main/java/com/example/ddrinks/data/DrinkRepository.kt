package com.example.ddrinks.data

import com.example.ddrinks.model.Drink

object DrinkRepository {
    val drinks = listOf(
        Drink("caipirinha", "Caipirinha", 10.0, 14.0, 18.0),
        Drink("mojito", "Mojito", 3.43, 7.43, 11.43),
        Drink("mojito_sa", "Mojito (Sem Álcool)", 2.0, 2.0, 2.0, true),
        Drink("sex_beach", "Sex on the Beach", 5.5, 9.5, 13.5),
        Drink("gin_tonica", "Gin Tônica", 5.95, 9.95, 13.95),
        Drink("moscow_mule", "Moscow Mule", 4.55, 8.55, 12.55),
        Drink("negroni", "Negroni", 7.58, 11.58, 15.58),
        Drink("aperol", "Aperol Spritz", 12.0, 16.0, 20.0),
         Drink("whisky_sour", "Whisky Sour", 6.26, 10.26, 14.26),
        Drink("cosmopolitan", "Cosmopolitan", 4.8, 8.8, 12.8)
    )

    val otherCostsKeys = listOf("Gelo", "Copos", "Decoração", "Funcionários", "Gasolina")

    // Descrições para o PDF profissional
    val descOuro = "Vodka Grey Goose, Gin Tanqueray, Espumante Chandon, Whisky Jack Daniels, Rum Bacardi, Martini Vermouth, Campari, Aperol, Cointreau, Tequila Jose Cuervo"
    val descPrata = "Vodka Absolut, Gin Gordons, Whisky Ballantines, Stock Triple Sec, Campari, Martini Vermouth, Tequila Jose Cuervo, Cointreau, Espumante Freixenet, Aperol"
    val descBronze = "Vodka Smirnoff, Gin Seagers, Whisky Passport, Espumante Salton Series, Rum Bacardi, Campari, Martini Vermouth, Stock Triple Sec, Tequila Tequileiros, Aperol"
}
