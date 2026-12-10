package vpasound.com.core.helper;

import org.springframework.stereotype.Component;

@Component
public class FormatPriceVnd {
	
	public String formatPrice(Number amount) {
	    if (amount == null) {
	        return "0 ₫";
	    }
	    java.text.DecimalFormatSymbols symbols = new java.text.DecimalFormatSymbols();
	    symbols.setGroupingSeparator('.');
	    java.text.DecimalFormat formatter = new java.text.DecimalFormat("#,###", symbols);
	    return formatter.format(amount) + " ₫";
	}
}
