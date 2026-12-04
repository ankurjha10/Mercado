package com.shopping.mercado.security;

import com.shopping.mercado.entity.User;
import com.shopping.mercado.entity.UserPrincipal;
import com.shopping.mercado.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserDetailServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        User  user = userRepository.findByIdentifier(identifier)
                .orElseThrow(() -> new UsernameNotFoundException(identifier));

        return new UserPrincipal(user);
    }
}
