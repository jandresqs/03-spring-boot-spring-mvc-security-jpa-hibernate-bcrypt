package dev.jaqs.springboot.demosecurity.dao;

import dev.jaqs.springboot.demosecurity.entity.Role;

public interface RoleDao {

	public Role findRoleByName(String theRoleName);
	
}
