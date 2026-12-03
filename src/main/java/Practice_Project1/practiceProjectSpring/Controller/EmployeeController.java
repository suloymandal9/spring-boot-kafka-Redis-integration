package Practice_Project1.practiceProjectSpring.Controller;


import Practice_Project1.practiceProjectSpring.Entity.Employee;
import Practice_Project1.practiceProjectSpring.Service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

//import java.awt.print.Pageable;
import org.springframework.data.domain.Pageable;
import java.util.List;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor

public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping("/getEmployeeByDepartmentId/{departmentId}")
    public ResponseEntity<List<?>> getEmployeesByDepartment(@PathVariable int departmentId){
        return ResponseEntity.ok(employeeService.getEmployeeByDepartment(departmentId));
    }

    @PostMapping("/department/{departmentId}")
    public ResponseEntity<?> createEmployee(@PathVariable int departmentId,
                                            @RequestBody Employee employee){

        return ResponseEntity.ok(employeeService.createEmployee(departmentId,employee));
    }

    @DeleteMapping("/department/{departmentId}")
    public ResponseEntity<?> deleteEmployee(@PathVariable int departmentId){
        return ResponseEntity.ok(employeeService.deleteEmployee(departmentId));
    }


    @GetMapping
    public ResponseEntity<Page<?>> getAllEmployees(

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size,

            @RequestParam(defaultValue = "name") String sortBy,

            @RequestParam(defaultValue = "asc") String direction
    ) {

//        Here, we are checking whether the client has provided valid values.
//                - page < 0 — page number cannot be negative.
//                - size < 1 — the client must request at least one employee.
//        - size > 100 — the client cannot request more than 100 employees per page.
//                - || — if any one of these conditions is true, throw an exception.
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page must be >= 0 and size must be between 1 and 100"
            );
        }

        if (!List.of("name", "salary", "employee_id").contains(sortBy)) {
            throw new IllegalArgumentException("Invalid sort field");
        }

//        Convert String into sorting direction
//        This tells Spring in which direction to sort (ascending or descending)
        Sort.Direction sortDirection =
                Sort.Direction.fromString(direction);

//        This tells Spring which field to sort and in which direction.
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sortBy)
        );

        return ResponseEntity.ok(
                employeeService.getAllEmployees(pageable)
        );
    }



}
