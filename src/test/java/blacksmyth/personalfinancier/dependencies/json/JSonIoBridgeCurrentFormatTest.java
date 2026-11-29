/**
 * Copyright (c) 2026, Lindsay Bradford and other Contributors.
 * All rights reserved.
 *
 * This program and the accompanying materials  are made available
 * under the terms of the BSD 3-Clause licence  which accompanies
 * this distribution, and is available at
 * http://opensource.org/licenses/BSD-3-Clause
 */

package blacksmyth.personalfinancier.dependencies.json;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.CoreMatchers.sameInstance;
import static org.hamcrest.MatcherAssert.assertThat;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Currency;

import org.junit.Test;

import blacksmyth.general.SortedArrayList;
import blacksmyth.personalfinancier.model.CashFlowFrequency;
import blacksmyth.personalfinancier.model.Money;
import blacksmyth.personalfinancier.model.budget.BudgetFileContent;
import blacksmyth.personalfinancier.model.budget.BudgetItem;
import blacksmyth.personalfinancier.model.inflation.InflationEntry;
import blacksmyth.personalfinancier.model.inflation.InflationFileContent;

/**
 * Guards the ability to load save files written in the current json-io format. Array elements
 * carry no @type of their own there, so their classes come from the declared types of the
 * fields holding them (e.g. ArrayList<BudgetItem>). Changing such a declaration, or the json-io
 * version, could stop earlier save files loading as the same objects; these tests would then fail.
 */
public class JSonIoBridgeCurrentFormatTest {

  // Budget content as written by json-io 4.119.0 for the real BudgetFileContent model.
  private static final String CURRENT_FORMAT_BUDGET_JSON = """
        {
          "@type": "blacksmyth.personalfinancier.model.budget.BudgetFileContent",
          "expenseCategories": [
            "Food",
            "Rent",
            "Utilities"
          ],
          "incomeCategories": [
            "Salary"
          ],
          "accounts": [
            {
              "@id": 1,
              "nickname": "Bills",
              "detail": "Bills Account Detail",
              "isBudgetAccount": true
            },
            {
              "@id": 2,
              "nickname": "General",
              "detail": "General Account Detail",
              "isBudgetAccount": true
            }
          ],
          "incomeItems": [
            {
              "category": "Salary",
              "description": "Pay",
              "budgettedAmount": {
                "currency": "AUD",
                "total": "4321.50",
                "rounding": "HALF_UP"
              },
              "frequency": "Fortnightly",
              "budgetAccount": {
                "@ref": 2
              }
            }
          ],
          "expenseItems": [
            {
              "category": "Rent",
              "description": "Flat",
              "budgettedAmount": {
                "currency": "AUD",
                "total": "1800.00",
                "rounding": "HALF_UP"
              },
              "frequency": "Monthly",
              "budgetAccount": {
                "@ref": 1
              }
            },
            {
              "category": "Food",
              "description": "Groceries",
              "budgettedAmount": {
                "currency": "AUD",
                "total": "0.10",
                "rounding": "HALF_EVEN"
              },
              "frequency": "Weekly",
              "budgetAccount": {
                "@ref": 1
              }
            }
          ]
        }
        """;

  // Inflation content as written by json-io 4.119.0 for the real InflationFileContent model.
  private static final String CURRENT_FORMAT_INFLATION_JSON = """
        {
          "@type": "blacksmyth.personalfinancier.model.inflation.InflationFileContent",
          "inflationList": [
            {
              "Date": "2025-03-31",
              "CPIValue": 2.4,
              "Target": 2.5,
              "Notes": "Q1"
            },
            {
              "Date": "2025-06-30",
              "CPIValue": null,
              "Target": 2.5,
              "Notes": null
            }
          ]
        }
        """;

  private static final IJSonSerialisationBridge<BudgetFileContent> budgetBridge =
      new JSonIoBridge<BudgetFileContent>();

  private static final IJSonSerialisationBridge<InflationFileContent> inflationBridge =
      new JSonIoBridge<InflationFileContent>();

  @Test
  public void Decode_CurrentFormatBudgetContent_DecodesToContent() {
    BudgetFileContent content = budgetBridge.fromJSon(CURRENT_FORMAT_BUDGET_JSON);

    assertThat(content, is(notNullValue()));
    assertThat(content.accounts.size(), is(2));
    assertThat(content.incomeItems.size(), is(1));
    assertThat(content.expenseItems.size(), is(2));
  }

  @Test
  public void Decode_CurrentFormatBudgetContent_CurrencyAndAmountsPreserved() {
    BudgetFileContent content = budgetBridge.fromJSon(CURRENT_FORMAT_BUDGET_JSON);

    BudgetItem income = content.incomeItems.get(0);
    Money incomeAmount = income.getBudgettedAmount();
    assertThat(incomeAmount.getCurrency(), is(Currency.getInstance("AUD")));
    assertThat(incomeAmount.getTotal().toPlainString(), is("4321.50"));
    assertThat(incomeAmount.getRounding(), is(RoundingMode.HALF_UP));
    assertThat(income.getFrequency(), is(CashFlowFrequency.Fortnightly));

    BudgetItem rent = content.expenseItems.get(0);
    assertThat(rent.getBudgettedAmount().getCurrency(), is(Currency.getInstance("AUD")));
    assertThat(rent.getBudgettedAmount().getTotal().toPlainString(), is("1800.00"));

    BudgetItem food = content.expenseItems.get(1);
    assertThat(food.getBudgettedAmount().getCurrency(), is(Currency.getInstance("AUD")));
    assertThat(food.getBudgettedAmount().getTotal().toPlainString(), is("0.10"));
    assertThat(food.getBudgettedAmount().getRounding(), is(RoundingMode.HALF_EVEN));
  }

  @Test
  public void Decode_CurrentFormatBudgetContent_SharedAccountReferencesPreserved() {
    BudgetFileContent content = budgetBridge.fromJSon(CURRENT_FORMAT_BUDGET_JSON);

    assertThat(content.expenseItems.get(0).getBudgetAccount().getNickname(), is("Bills"));
    assertThat(
        content.expenseItems.get(1).getBudgetAccount(),
        is(sameInstance(content.expenseItems.get(0).getBudgetAccount()))
    );
    assertThat(content.incomeItems.get(0).getBudgetAccount().getNickname(), is("General"));
  }

  @Test
  public void Decode_CurrentFormatInflationContent_EntriesDecodedWithTypesFromDeclarations() {
    InflationFileContent content = inflationBridge.fromJSon(CURRENT_FORMAT_INFLATION_JSON);

    assertThat(content, is(notNullValue()));
    assertThat(content.inflationList.getClass() == SortedArrayList.class, is(true));
    assertThat(content.inflationList.size(), is(2));

    InflationEntry first = content.inflationList.get(0);
    assertThat(first.getDate(), is(LocalDate.of(2025, 3, 31)));
    assertThat(first.getCPIValue(), is(2.4));
    assertThat(first.getTarget(), is(2.5));
    assertThat(first.getNotes(), is("Q1"));

    InflationEntry second = content.inflationList.get(1);
    assertThat(second.getDate(), is(LocalDate.of(2025, 6, 30)));
    assertThat(second.getCPIValue(), is(nullValue()));
    assertThat(second.getTarget(), is(2.5));
    assertThat(second.getNotes(), is(nullValue()));
  }
}
