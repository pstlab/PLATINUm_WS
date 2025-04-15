package it.cnr.istc.platinum.ws.app.view;

import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


/**
 * REST API Controller - MVC Pattern
 */

//@RestController
@Controller
@EnableMongoRepositories
public class PlatinumWsAppViewController {

	/**
	 * 
	 * @return
	 */
	@GetMapping("/")
	public String home() {
        return "index";
	}

	/**
	 * 
	 * @param file
	 * @param redirectAttributes
	 * @return
	 */
	@PostMapping("/upload")
    public String handleFileUpload(@RequestParam("file") MultipartFile file,
                                   RedirectAttributes redirectAttributes) {
        if (file.isEmpty()) {
            redirectAttributes.addFlashAttribute("message", "Please select a file to upload.");
        } else {


            // TODO: Process the file for planning tool config
            redirectAttributes.addFlashAttribute("message", "File '" + file.getOriginalFilename() + "' uploaded successfully!");
        }
        return "redirect:/";
    }
}
